package br.ufg.inf.petcare.clinica.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Tabela associativa da relação <b>N:M</b> entre {@link Atendimento} e {@link Procedimento}
 * ({@code atendimento_procedimento}). Guarda a quantidade e o preço praticado no dia, para que a
 * fatura não mude se o catálogo for reajustado. O par (atendimento, procedimento) é único.
 */
@DatabaseTable(tableName = "atendimento_procedimento")
public class AtendimentoProcedimento {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(foreign = true, canBeNull = false, uniqueCombo = true, columnName = "atendimento_id")
    private Atendimento atendimento;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, uniqueCombo = true,
            columnName = "procedimento_id")
    private Procedimento procedimento;

    @DatabaseField(canBeNull = false)
    private int quantidade;

    @DatabaseField(canBeNull = false)
    private long precoUnitarioCentavos;

    /** Exigido pelo ORMLite. */
    public AtendimentoProcedimento() {
    }

    public AtendimentoProcedimento(Atendimento atendimento, Procedimento procedimento, int quantidade) {
        this.atendimento = atendimento;
        this.procedimento = procedimento;
        this.quantidade = quantidade;
        this.precoUnitarioCentavos = procedimento.getPrecoCentavos();
    }

    public Integer getId() { return id; }
    public Atendimento getAtendimento() { return atendimento; }
    public Procedimento getProcedimento() { return procedimento; }
    public int getQuantidade() { return quantidade; }
    public long getPrecoUnitarioCentavos() { return precoUnitarioCentavos; }

    public long subtotalCentavos() {
        return precoUnitarioCentavos * quantidade;
    }
}
