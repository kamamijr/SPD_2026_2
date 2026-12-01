package br.ufg.inf.petcare.clinica.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/** Médico-veterinário. Tabela {@code veterinario}; 1:N com {@link Atendimento}. */
@DatabaseTable(tableName = "veterinario")
public class Veterinario {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false)
    private String nome;

    /** Registro no conselho (CRMV), único. */
    @DatabaseField(canBeNull = false, unique = true)
    private String crmv;

    /** Exigido pelo ORMLite. */
    public Veterinario() {
    }

    public Veterinario(String nome, String crmv) {
        this.nome = nome;
        this.crmv = crmv;
    }

    public Integer getId() { return id; }
    public String getNome() { return nome; }
    public String getCrmv() { return crmv; }
}
