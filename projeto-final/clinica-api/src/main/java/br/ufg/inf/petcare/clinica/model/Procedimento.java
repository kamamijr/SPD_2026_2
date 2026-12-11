package br.ufg.inf.petcare.clinica.model;

import br.ufg.inf.petcare.clinica.model.Enums.TipoProcedimento;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Item do catálogo (consulta, exame, vacina, cirurgia...). Tabela {@code procedimento}.
 * O preço é guardado em <b>centavos</b> (INTEGER) para evitar erro de arredondamento.
 */
@DatabaseTable(tableName = "procedimento")
public class Procedimento {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false, unique = true)
    private String codigo;

    @DatabaseField(canBeNull = false)
    private String descricao;

    @DatabaseField(dataType = DataType.ENUM_STRING, canBeNull = false)
    private TipoProcedimento tipo;

    @DatabaseField(canBeNull = false)
    private long precoCentavos;

    /** Exigido pelo ORMLite. */
    public Procedimento() {
    }

    public Procedimento(String codigo, String descricao, TipoProcedimento tipo, long precoCentavos) {
        this.codigo = codigo;
        this.descricao = descricao;
        this.tipo = tipo;
        this.precoCentavos = precoCentavos;
    }

    public Integer getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getDescricao() { return descricao; }
    public TipoProcedimento getTipo() { return tipo; }
    public long getPrecoCentavos() { return precoCentavos; }
}
