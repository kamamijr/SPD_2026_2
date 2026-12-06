package br.ufg.inf.petcare.clinica.model;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * <b>Transactional Outbox</b>: o evento é gravado nesta tabela <em>na mesma transação</em> da
 * alteração de negócio. Um relay publica as linhas pendentes no Redis depois. Assim nunca existe
 * "dado salvo sem evento" nem "evento publicado de dado que sofreu rollback".
 */
@DatabaseTable(tableName = "outbox_evento")
public class OutboxEvento {

    @DatabaseField(generatedId = true)
    private Long id;

    @DatabaseField(canBeNull = false, unique = true)
    private String eventId;

    @DatabaseField(canBeNull = false)
    private String tipo;

    /** Envelope JSON completo, pronto para o XADD. */
    @DatabaseField(canBeNull = false, dataType = DataType.LONG_STRING)
    private String payload;

    @DatabaseField(canBeNull = false)
    private String criadoEm;

    /** Nulo enquanto pendente. */
    @DatabaseField(index = true)
    private String publicadoEm;

    /** Id da entrada no Redis Stream (ex.: {@code 1765100000000-0}). */
    @DatabaseField
    private String idStream;

    /** Exigido pelo ORMLite. */
    public OutboxEvento() {
    }

    public OutboxEvento(String eventId, String tipo, String payload, String criadoEm) {
        this.eventId = eventId;
        this.tipo = tipo;
        this.payload = payload;
        this.criadoEm = criadoEm;
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getTipo() { return tipo; }
    public String getPayload() { return payload; }
    public String getCriadoEm() { return criadoEm; }
    public String getPublicadoEm() { return publicadoEm; }
    public String getIdStream() { return idStream; }

    public void marcarPublicado(String quando, String idStream) {
        this.publicadoEm = quando;
        this.idStream = idStream;
    }
}
