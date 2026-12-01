package br.ufg.inf.petcare.clinica.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/** Animal (paciente). Tabela {@code animal}; N:1 com {@link Tutor} pela coluna {@code tutor_id}. */
@DatabaseTable(tableName = "animal")
public class Animal {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false)
    private String nome;

    @DatabaseField(canBeNull = false)
    private String especie;

    @DatabaseField
    private String raca;

    /** Data de nascimento ISO-8601 ({@code yyyy-MM-dd}), TEXT no SQLite. */
    @DatabaseField
    private String nascimento;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, columnName = "tutor_id")
    private Tutor tutor;

    /** Exigido pelo ORMLite. */
    public Animal() {
    }

    public Animal(String nome, String especie, String raca, String nascimento, Tutor tutor) {
        this.nome = nome;
        this.especie = especie;
        this.raca = raca;
        this.nascimento = nascimento;
        this.tutor = tutor;
    }

    public Integer getId() { return id; }
    public String getNome() { return nome; }
    public String getEspecie() { return especie; }
    public String getRaca() { return raca; }
    public String getNascimento() { return nascimento; }
    public Tutor getTutor() { return tutor; }
}
