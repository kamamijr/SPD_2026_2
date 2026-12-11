package br.ufg.inf.petcare.integracao;

/**
 * Porta de saída para publicar um evento em um stream. A implementação real é
 * {@link RedisStreamPublicador}; os testes usam implementações em memória.
 */
@FunctionalInterface
public interface PublicadorStream {

    /**
     * Acrescenta o evento ao final do stream (XADD).
     *
     * @return o id atribuído pelo Redis à entrada (ex.: {@code 1733572800000-0})
     */
    String publicar(String stream, EventoIntegracao evento);
}
