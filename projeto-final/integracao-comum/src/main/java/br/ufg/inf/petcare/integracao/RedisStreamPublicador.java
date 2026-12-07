package br.ufg.inf.petcare.integracao;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.api.StatefulRedisConnection;

import java.time.Duration;
import java.util.Map;

/**
 * Publica eventos em Redis Streams com o cliente Lettuce ({@code XADD stream * evento <json>}).
 * A conexão é aberta sob demanda e reaproveitada.
 */
public class RedisStreamPublicador implements PublicadorStream, AutoCloseable {

    private final RedisClient client;
    private StatefulRedisConnection<String, String> conexao;

    public RedisStreamPublicador(String redisUri) {
        this.client = RedisClient.create(redisUri);
        this.client.setOptions(ClientOptions.builder()
                .socketOptions(SocketOptions.builder().connectTimeout(Duration.ofSeconds(3)).build())
                .build());
    }

    @Override
    public synchronized String publicar(String stream, EventoIntegracao evento) {
        return conexao().sync().xadd(stream, Map.of(Streams.CAMPO_EVENTO, evento.toJson()));
    }

    private StatefulRedisConnection<String, String> conexao() {
        if (conexao == null || !conexao.isOpen()) {
            conexao = client.connect();
        }
        return conexao;
    }

    @Override
    public synchronized void close() {
        if (conexao != null) {
            conexao.close();
        }
        client.shutdown();
    }
}
