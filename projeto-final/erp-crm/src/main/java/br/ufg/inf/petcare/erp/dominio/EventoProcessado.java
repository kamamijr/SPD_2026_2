package br.ufg.inf.petcare.erp.dominio;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Registro de idempotência (coleção {@code eventos_processados}): o {@code _id} é o
 * {@code eventId}. Como os streams entregam "pelo menos uma vez", um evento repetido é reconhecido
 * aqui e descartado (<b>Idempotent Receiver</b>).
 */
@Document(collection = "eventos_processados")
public class EventoProcessado {

    @Id
    private String eventId;
    private String origem;
    private String tipo;
    private Instant processadoEm;

    public EventoProcessado() {
    }

    public EventoProcessado(String eventId, String origem, String tipo, Instant processadoEm) {
        this.eventId = eventId;
        this.origem = origem;
        this.tipo = tipo;
        this.processadoEm = processadoEm;
    }

    public String getEventId() { return eventId; }
    public String getOrigem() { return origem; }
    public String getTipo() { return tipo; }
    public Instant getProcessadoEm() { return processadoEm; }
}
