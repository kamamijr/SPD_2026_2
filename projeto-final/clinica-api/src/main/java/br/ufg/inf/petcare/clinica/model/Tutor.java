package br.ufg.inf.petcare.clinica.model;

import br.ufg.inf.petcare.clinica.model.Enums.StatusFinanceiro;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Tutor (dono) dos animais. Tabela {@code tutor}. O CPF é guardado <b>formatado</b>
 * ({@code 111.222.333-44}), formato legado da Clínica; a LifeCare guarda só dígitos.
 * Relacionamento 1:N com {@link Animal}.
 */
@DatabaseTable(tableName = "tutor")
public class Tutor {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false)
    private String nome;

    @DatabaseField(canBeNull = false, unique = true)
    private String cpf;

    @DatabaseField
    private String telefone;

    @DatabaseField
    private String email;

    @DatabaseField(dataType = DataType.ENUM_STRING, canBeNull = false)
    private StatusFinanceiro statusFinanceiro = StatusFinanceiro.ADIMPLENTE;

    /** Instante de cadastro, ISO-8601 (TEXT no SQLite). */
    @DatabaseField(canBeNull = false)
    private String criadoEm;

    /** Exigido pelo ORMLite. */
    public Tutor() {
    }

    public Tutor(String nome, String cpf, String telefone, String email, String criadoEm) {
        this.nome = nome;
        this.cpf = cpf;
        this.telefone = telefone;
        this.email = email;
        this.criadoEm = criadoEm;
    }

    public Integer getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getCpf() { return cpf; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public StatusFinanceiro getStatusFinanceiro() { return statusFinanceiro; }
    public void setStatusFinanceiro(StatusFinanceiro statusFinanceiro) { this.statusFinanceiro = statusFinanceiro; }
    public String getCriadoEm() { return criadoEm; }
}
