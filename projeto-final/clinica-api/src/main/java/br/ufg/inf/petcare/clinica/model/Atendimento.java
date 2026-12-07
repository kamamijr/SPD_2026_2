package br.ufg.inf.petcare.clinica.model;

import br.ufg.inf.petcare.clinica.model.Enums.StatusAtendimento;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Atendimento de um animal por um veterinário. Tabela {@code atendimento}.
 * N:1 com {@link Animal} e {@link Veterinario}; N:M com {@link Procedimento} através de
 * {@link AtendimentoProcedimento}; 1:1 com {@link Fatura}.
 */
@DatabaseTable(tableName = "atendimento")
public class Atendimento {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, columnName = "animal_id")
    private Animal animal;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, columnName = "veterinario_id")
    private Veterinario veterinario;

    /** Data/hora ISO-8601, TEXT no SQLite. */
    @DatabaseField(canBeNull = false)
    private String dataHora;

    @DatabaseField(dataType = DataType.ENUM_STRING, canBeNull = false)
    private StatusAtendimento status = StatusAtendimento.ABERTO;

    @DatabaseField
    private String observacoes;

    /** Exigido pelo ORMLite. */
    public Atendimento() {
    }

    public Atendimento(Animal animal, Veterinario veterinario, String dataHora, String observacoes) {
        this.animal = animal;
        this.veterinario = veterinario;
        this.dataHora = dataHora;
        this.observacoes = observacoes;
    }

    public Integer getId() { return id; }
    public Animal getAnimal() { return animal; }
    public Veterinario getVeterinario() { return veterinario; }
    public String getDataHora() { return dataHora; }
    public StatusAtendimento getStatus() { return status; }
    public void setStatus(StatusAtendimento status) { this.status = status; }
    public String getObservacoes() { return observacoes; }
}
