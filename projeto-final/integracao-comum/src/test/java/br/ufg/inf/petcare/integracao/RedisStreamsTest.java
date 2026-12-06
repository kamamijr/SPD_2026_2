package br.ufg.inf.petcare.integracao;

import io.lettuce.core.RedisClient;
import io.lettuce.core.StreamMessage;
import io.lettuce.core.api.StatefulRedisConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes com Redis real (5.0+). São ignorados se não houver Redis em {@code REDIS_URI}
 * (padrão {@code redis://localhost:6379}). Cada teste usa um stream com nome único.
 */
class RedisStreamsTest {

    private static final String URI = System.getenv().getOrDefault("REDIS_URI", "redis://localhost:6379");

    private RedisClient client;
    private StatefulRedisConnection<String, String> conexao;
    private String stream;

    @BeforeEach
    void conectar() {
        client = RedisClient.create(URI);
        try {
            conexao = client.connect();
        } catch (RuntimeException e) {
            client.shutdown();
            Assumptions.assumeTrue(false, "Redis indisponível em " + URI + " - teste ignorado");
        }
        stream = "teste:" + UUID.randomUUID();
    }

    @AfterEach
    void limpar() {
        if (conexao != null) {
            conexao.sync().del(stream);
            conexao.close();
            client.shutdown();
        }
    }

    private static void aguardar(java.util.function.BooleanSupplier condicao) throws InterruptedException {
        long fim = System.currentTimeMillis() + 10_000;
        while (!condicao.getAsBoolean()) {
            if (System.currentTimeMillis() > fim) {
                fail("tempo esgotado");
            }
            Thread.sleep(50);
        }
    }

    @Test
    void publicadorGravaNoStreamEConsumidorRecebeEConfirma() throws Exception {
        List<EventoIntegracao> recebidos = new CopyOnWriteArrayList<>();
        try (RedisStreamPublicador pub = new RedisStreamPublicador(URI);
             ConsumidorStream consumidor = new ConsumidorStream(URI, stream, "g1", "c1", recebidos::add, 3)) {
            consumidor.iniciar();
            EventoIntegracao e1 = EventoIntegracao.novo("A", "CLINICA", Map.of("n", 1));
            EventoIntegracao e2 = EventoIntegracao.novo("B", "CLINICA", Map.of("n", 2));
            pub.publicar(stream, e1);
            pub.publicar(stream, e2);

            aguardar(() -> recebidos.size() == 2);
            assertEquals(List.of(e1.eventId(), e2.eventId()),
                    recebidos.stream().map(EventoIntegracao::eventId).toList(), "ordem preservada");
            aguardar(() -> conexao.sync().xpending(stream, "g1").getCount() == 0);
        }
        assertEquals(2, conexao.sync().xlen(stream), "o stream guarda o histórico (durável)");
    }

    @Test
    void mensagemPublicadaAntesDoConsumidorExistirNaoSePerde() throws Exception {
        try (RedisStreamPublicador pub = new RedisStreamPublicador(URI)) {
            // grupo criado lendo do início ("0"): o evento anterior ainda será entregue
            pub.publicar(stream, EventoIntegracao.novo("Antigo", "LIFECARE", Map.of()));
        }
        List<EventoIntegracao> recebidos = new CopyOnWriteArrayList<>();
        try (ConsumidorStream consumidor = new ConsumidorStream(URI, stream, "g1", "c1", recebidos::add, 3)) {
            consumidor.iniciar();
            aguardar(() -> recebidos.size() == 1);
        }
        assertEquals("Antigo", recebidos.get(0).tipo());
    }

    @Test
    void falhaTemporariaEReentregueEDepoisConfirmada() throws Exception {
        AtomicInteger chamadas = new AtomicInteger();
        try (RedisStreamPublicador pub = new RedisStreamPublicador(URI);
             ConsumidorStream consumidor = new ConsumidorStream(URI, stream, "g1", "c1", e -> {
                 if (chamadas.incrementAndGet() == 1) {
                     throw new IllegalStateException("falha temporária");
                 }
             }, 3)) {
            consumidor.iniciar();
            pub.publicar(stream, EventoIntegracao.novo("X", "CLINICA", Map.of()));
            aguardar(() -> chamadas.get() >= 2);
            aguardar(() -> conexao.sync().xpending(stream, "g1").getCount() == 0);
        }
        assertEquals(2, chamadas.get(), "1 falha + 1 sucesso");
    }

    @Test
    void falhaPersistenteVaiParaDlqEELiberaOStream() throws Exception {
        String eventId;
        long dlqAntes = conexao.sync().xlen(Streams.DLQ);
        try (RedisStreamPublicador pub = new RedisStreamPublicador(URI);
             ConsumidorStream consumidor = new ConsumidorStream(URI, stream, "g1", "c1", e -> {
                 throw new IllegalStateException("sempre falha");
             }, 3)) {
            consumidor.iniciar();
            EventoIntegracao e = EventoIntegracao.novo("Ruim", "CLINICA", Map.of());
            eventId = e.eventId();
            pub.publicar(stream, e);
            aguardar(() -> conexao.sync().xlen(Streams.DLQ) > dlqAntes);
            aguardar(() -> conexao.sync().xpending(stream, "g1").getCount() == 0);
        }
        List<StreamMessage<String, String>> dlq = conexao.sync().xrevrange(Streams.DLQ, io.lettuce.core.Range.create("-", "+"),
                io.lettuce.core.Limit.from(1));
        assertTrue(dlq.get(0).getBody().get(Streams.CAMPO_EVENTO).contains(eventId));
        assertEquals(stream, dlq.get(0).getBody().get("stream"));
    }
}
