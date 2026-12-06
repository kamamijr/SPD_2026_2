package br.ufg.inf.petcare.clinica.model;

import br.ufg.inf.petcare.clinica.model.Enums.StatusFatura;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Fatura de um atendimento. Tabela {@code fatura}. Relação <b>1:1</b> com {@link Atendimento}:
 * a coluna {@code atendimento_id} é UNIQUE, então o banco recusa uma segunda fatura.
 */
@DatabaseTable(tableName = "fatura")
public class Fatura {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, unique = true,
            columnName = "atendimento_id")
    private Atendimento atendimento;

    @DatabaseField(canBeNull = false)
    private long valorCentavos;

    /** Vencimento ISO-8601 ({@code yyyy-MM-dd}). */
    @DatabaseField(canBeNull = false)
    private String vencimento;

    @DatabaseField(dataType = DataType.ENUM_STRING, canBeNull = false)
    private StatusFatura status = StatusFatura.ABERTA;

    @DatabaseField(canBeNull = false)
    private String emitidaEm;

    @DatabaseField
    private String pagaEm;

    /** Exigido pelo ORMLite. */
    public Fatura() {
    }

    public Fatura(Atendimento atendimento, long valorCentavos, String vencimento, String emitidaEm) {
        this.atendimento = atendimento;
        this.valorCentavos = valorCentavos;
        this.vencimento = vencimento;
        this.emitidaEm = emitidaEm;
    }

    public Integer getId() { return id; }
    public Atendimento getAtendimento() { return atendimento; }
    public long getValorCentavos() { return valorCentavos; }
    public String getVencimento() { return vencimento; }
    public StatusFatura getStatus() { return status; }
    public void setStatus(StatusFatura status) { this.status = status; }
    public String getEmitidaEm() { return emitidaEm; }
    public String getPagaEm() { return pagaEm; }
    public void setPagaEm(String pagaEm) { this.pagaEm = pagaEm; }
}
