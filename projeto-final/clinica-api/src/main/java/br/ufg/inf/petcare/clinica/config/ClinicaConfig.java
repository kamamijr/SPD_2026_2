package br.ufg.inf.petcare.clinica.config;

import br.ufg.inf.petcare.clinica.persistencia.BancoClinica;
import br.ufg.inf.petcare.integracao.RedisStreamPublicador;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Beans de infraestrutura: banco SQLite e publicador do Redis Stream. */
@Configuration
public class ClinicaConfig {

    @Bean(destroyMethod = "close")
    public BancoClinica bancoClinica(@Value("${clinica.banco:clinica.db}") String arquivo) {
        return new BancoClinica(arquivo);
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(name = "petcare.integracao.habilitada", havingValue = "true", matchIfMissing = true)
    public RedisStreamPublicador publicadorStream(@Value("${petcare.redis.uri:redis://localhost:6379}") String uri) {
        return new RedisStreamPublicador(uri);
    }
}
