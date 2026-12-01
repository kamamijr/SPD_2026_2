package br.ufg.inf.petcare.integracao;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisCommandExecutionException;
import io.lettuce.core.StreamMessage;
import io.lettuce.core.XGroupCreateArgs;
import io.lettuce.core.XReadArgs;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Consumidor de um Redis Stream dentro de um <b>grupo de consumidores</b> (XREADGROUP), com
 * confirmação explícita (XACK). Garante entrega <em>pelo menos uma vez</em>:
 *
 * <ul>
 *   <li>a mensagem só é confirmada (XACK) depois que o {@code handler} termina sem exceção;</li>
 *   <li>se o handler falhar, a mensagem continua pendente e é entregue de novo;</li>
 *   <li>após {@code maxTentativas} falhas ela vai para o stream {@link Streams#DLQ} e é confirmada;</li>
 *   <li>ao reiniciar, as mensagens pendentes deste consumidor são lidas primeiro (id {@code 0}).</li>
 * </ul>
 *
 * <p>Como pode haver entrega repetida, o handler deve ser idempotente (o ERP usa o {@code eventId}).</p>
 */
public class ConsumidorStream implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(ConsumidorStream.class);

    private final String redisUri;
    private final String stream;
    private final String grupo;
    private final String nomeConsumidor;
    private final Consumer<EventoIntegracao> handler;
    private final int maxTentativas;
    private final Map<String, Integer> tentativas = new HashMap<>();

    private volatile boolean rodando;
    private Thread thread;
    private RedisClient client;
    private StatefulRedisConnection<String, String> conexao;

    public ConsumidorStream(String redisUri, String stream, String grupo, String nomeConsumidor,
                            Consumer<EventoIntegracao> handler, int maxTentativas) {
        this.redisUri = redisUri;
        this.stream = stream;
        this.grupo = grupo;
        this.nomeConsumidor = nomeConsumidor;
        this.handler = handler;
        this.maxTentativas = maxTentativas;
    }

    /**
     * Inicia a thread de leitura. A conexão e a criação do grupo acontecem na própria thread, com
     * novas tentativas a cada 2 s: se o Redis estiver fora do ar, a aplicação sobe mesmo assim e
     * passa a consumir quando ele voltar.
     */
    public synchronized void iniciar() {
        client = RedisClient.create(redisUri);
        rodando = true;
        thread = new Thread(this::laco, "consumidor-" + stream);
        thread.setDaemon(true);
        thread.start();
    }

    private boolean conectar() {
        try {
            conexao = client.connect();
            criarGrupoSeNaoExistir(conexao.sync());
            LOG.info("Consumindo stream '{}' no grupo '{}' como '{}'", stream, grupo, nomeConsumidor);
            return true;
        } catch (RuntimeException e) {
            LOG.warn("Redis indisponível para o stream {} ({}); nova tentativa em 2 s", stream, e.toString());
            if (conexao != null) {
                conexao.close();
                conexao = null;
            }
            return false;
        }
    }

    private void criarGrupoSeNaoExistir(RedisCommands<String, String> cmd) {
        try {
            cmd.xgroupCreate(XReadArgs.StreamOffset.from(stream, "0"), grupo, XGroupCreateArgs.Builder.mkstream());
        } catch (RedisCommandExecutionException e) {
            if (e.getMessage() == null || !e.getMessage().contains("BUSYGROUP")) {
                throw e;
            }
        }
    }

    private void laco() {
        while (rodando && !conectar()) {
            dormir(2000);
        }
        if (!rodando) {
            return;
        }
        RedisCommands<String, String> cmd = conexao.sync();
        io.lettuce.core.Consumer<String> consumidor = io.lettuce.core.Consumer.from(grupo, nomeConsumidor);
        while (rodando) {
            try {
                // 1) pendentes deste consumidor (falharam antes ou ficaram de uma execução anterior)
                List<StreamMessage<String, String>> pendentes = cmd.xreadgroup(consumidor,
                        XReadArgs.Builder.count(50), XReadArgs.StreamOffset.from(stream, "0"));
                boolean houveFalha = processar(cmd, pendentes);
                if (houveFalha) {
                    Thread.sleep(500); // espera antes de tentar de novo
                    continue;
                }
                // 2) mensagens novas (bloqueia até 1 s)
                List<StreamMessage<String, String>> novas = cmd.xreadgroup(consumidor,
                        XReadArgs.Builder.block(Duration.ofSeconds(1)).count(50),
                        XReadArgs.StreamOffset.lastConsumed(stream));
                processar(cmd, novas);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (RuntimeException e) {
                if (rodando) {
                    LOG.warn("Erro lendo o stream {}: {}", stream, e.toString());
                    dormir(1000);
                }
            }
        }
    }

    /** @return true se alguma mensagem falhou e continua pendente */
    private boolean processar(RedisCommands<String, String> cmd, List<StreamMessage<String, String>> mensagens) {
        boolean falhou = false;
        if (mensagens == null) {
            return false;
        }
        for (StreamMessage<String, String> msg : mensagens) {
            String json = msg.getBody() == null ? null : msg.getBody().get(Streams.CAMPO_EVENTO);
            if (json == null) {
                cmd.xack(stream, grupo, msg.getId()); // entrada vazia/removida: nada a fazer
                continue;
            }
            try {
                handler.accept(EventoIntegracao.fromJson(json));
                cmd.xack(stream, grupo, msg.getId());
                tentativas.remove(msg.getId());
            } catch (RuntimeException e) {
                int n = tentativas.merge(msg.getId(), 1, Integer::sum);
                if (n >= maxTentativas) {
                    LOG.error("Mensagem {} do stream {} falhou {} vezes; enviada para {}: {}",
                            msg.getId(), stream, n, Streams.DLQ, e.toString());
                    cmd.xadd(Streams.DLQ, Map.of("stream", stream, "id", msg.getId(),
                            "motivo", String.valueOf(e), Streams.CAMPO_EVENTO, json));
                    cmd.xack(stream, grupo, msg.getId());
                    tentativas.remove(msg.getId());
                } else {
                    LOG.warn("Mensagem {} do stream {} falhou (tentativa {}/{}): {}",
                            msg.getId(), stream, n, maxTentativas, e.toString());
                    falhou = true;
                }
            }
        }
        return falhou;
    }

    private static void dormir(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public synchronized void close() {
        rodando = false;
        if (thread != null) {
            try {
                thread.join(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (conexao != null) {
            conexao.close();
        }
        if (client != null) {
            client.shutdown();
        }
    }
}
