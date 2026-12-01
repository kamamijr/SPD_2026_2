package br.ufg.inf.petcare.clinica.servico;

import br.ufg.inf.petcare.integracao.ConsumidorStream;
import br.ufg.inf.petcare.integracao.EventoIntegracao;
import br.ufg.inf.petcare.integracao.Streams;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Consome {@code petcare:comandos} no grupo {@code clinica}. Hoje trata {@code CreditoAlterado}:
 * quando o ERP bloqueia o crédito consolidado de uma pessoa, a Clínica a marca como INADIMPLENTE.
 */
@Component
@ConditionalOnProperty(name = "petcare.integracao.habilitada", havingValue = "true", matchIfMissing = true)
public class ConsumidorComandos {

    private static final Logger LOG = LoggerFactory.getLogger(ConsumidorComandos.class);

    private final ClinicaServico servico;
    private final String redisUri;
    private ConsumidorStream consumidor;

    public ConsumidorComandos(ClinicaServico servico, @Value("${petcare.redis.uri:redis://localhost:6379}") String redisUri) {
        this.servico = servico;
        this.redisUri = redisUri;
    }

    @PostConstruct
    void iniciar() {
        consumidor = new ConsumidorStream(redisUri, Streams.COMANDOS, Streams.GRUPO_CLINICA, "clinica-1", this::tratar, 5);
        consumidor.iniciar();
    }

    /** Trata um comando; tipos desconhecidos são ignorados (o stream é compartilhado). */
    public void tratar(EventoIntegracao comando) {
        if (!"CreditoAlterado".equals(comando.tipo())) {
            return;
        }
        String cpf = comando.dados().path("cpf").asText();
        boolean bloqueado = comando.dados().path("bloqueado").asBoolean();
        boolean aplicado = servico.aplicarCreditoAlterado(cpf, bloqueado);
        LOG.info("COMANDO CreditoAlterado cpf={} bloqueado={} -> {}", cpf, bloqueado,
                aplicado ? "tutor atualizado" : "não é cliente da Clínica (ignorado)");
    }

    @PreDestroy
    void parar() {
        if (consumidor != null) {
            consumidor.close();
        }
    }
}
