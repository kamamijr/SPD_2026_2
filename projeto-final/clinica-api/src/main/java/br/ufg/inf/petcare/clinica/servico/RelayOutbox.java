package br.ufg.inf.petcare.clinica.servico;

import br.ufg.inf.petcare.clinica.model.OutboxEvento;
import br.ufg.inf.petcare.integracao.EventoIntegracao;
import br.ufg.inf.petcare.integracao.PublicadorStream;
import br.ufg.inf.petcare.integracao.Streams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Relay do outbox: a cada {@code petcare.outbox.intervalo-ms} publica no stream
 * {@code petcare:eventos:clinica} os eventos ainda não publicados, <b>em ordem</b>. Se o Redis
 * falhar, para no primeiro erro (preserva a ordem) e tenta de novo no próximo ciclo.
 * Entrega pelo menos uma vez: se cair entre o XADD e a marcação, o evento sai duplicado e o ERP
 * descarta pela chave {@code eventId}.
 */
@Component
@ConditionalOnProperty(name = "petcare.integracao.habilitada", havingValue = "true", matchIfMissing = true)
public class RelayOutbox {

    private static final Logger LOG = LoggerFactory.getLogger(RelayOutbox.class);

    private final ClinicaServico servico;
    private final PublicadorStream publicador;

    public RelayOutbox(ClinicaServico servico, PublicadorStream publicador) {
        this.servico = servico;
        this.publicador = publicador;
    }

    @Scheduled(fixedDelayString = "${petcare.outbox.intervalo-ms:500}")
    public void agendado() {
        publicarPendentes(100);
    }

    /** @return quantos eventos foram publicados nesta rodada */
    public int publicarPendentes(int max) {
        List<OutboxEvento> pendentes = servico.outboxPendentes(max);
        int publicados = 0;
        for (OutboxEvento evento : pendentes) {
            try {
                String idStream = publicador.publicar(Streams.EVENTOS_CLINICA, EventoIntegracao.fromJson(evento.getPayload()));
                servico.marcarPublicado(evento, idStream);
                publicados++;
                LOG.info("PUBLICADO {} eventId={} -> {} {}", evento.getTipo(), evento.getEventId(), Streams.EVENTOS_CLINICA, idStream);
            } catch (RuntimeException e) {
                LOG.warn("Redis indisponível; {} evento(s) aguardando no outbox: {}", pendentes.size() - publicados, e.toString());
                break;
            }
        }
        return publicados;
    }
}
