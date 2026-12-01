package br.ufg.inf.petcare.erp.dominio;

import br.ufg.inf.petcare.erp.dominio.Tipos.MotivoCredito;
import br.ufg.inf.petcare.erp.dominio.Tipos.Origem;
import br.ufg.inf.petcare.erp.dominio.Tipos.StatusCredito;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * <b>Pessoa unificada (cliente 360)</b>, coleção {@code pessoas}. É o registro "de ouro" do
 * Modelo de Dados Canônico: uma pessoa por CPF, com os vínculos para o Tutor da Clínica e o
 * Cliente da LifeCare, os pets das duas unidades (subdocumentos) e a situação de crédito do grupo.
 *
 * <pre>
 * { _id: "uuid", cpf: "11122233344", nome, email, telefone,
 *   vinculos: { tutorIdClinica: 7, clienteIdLifecare: "uuid" },
 *   pets: [ { nome, especie, origem: "CLINICA", idOrigem: "3" } ],
 *   credito: { status: "BLOQUEADO", motivo: "AUTOMATICO", alteradoEm },
 *   limiteCredito: Decimal128, versao: 4 }
 * </pre>
 */
@Document(collection = "pessoas")
public class Pessoa {

    @Id
    private String id;

    /** CPF normalizado (só dígitos): chave de unificação. Índice único. */
    private String cpf;
    private String nome;
    private String email;
    private String telefone;
    private Vinculos vinculos = new Vinculos();
    private List<PetResumo> pets = new ArrayList<>();
    private Credito credito = new Credito();

    /** Limite específico da pessoa; nulo = limite padrão do grupo. */
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal limiteCredito;

    private Instant criadoEm;
    private Instant atualizadoEm;

    /** Controle de concorrência otimista: duas gravações simultâneas não se sobrescrevem. */
    @Version
    private Long versao;

    public Pessoa() {
    }

    public Pessoa(String id, String cpf, Instant criadoEm) {
        this.id = id;
        this.cpf = cpf;
        this.criadoEm = criadoEm;
        this.atualizadoEm = criadoEm;
    }

    /** Liga a pessoa ao registro de uma unidade. */
    public void vincular(Origem origem, String idOrigem) {
        if (origem == Origem.CLINICA) {
            vinculos.setTutorIdClinica(Integer.valueOf(idOrigem));
        } else {
            vinculos.setClienteIdLifecare(idOrigem);
        }
    }

    /** Última escrita vence para os dados de contato; valores nulos não apagam o que existe. */
    public void atualizarContato(String nome, String email, String telefone, Instant quando) {
        if (nome != null && !nome.isBlank()) {
            this.nome = nome;
        }
        if (email != null && !email.isBlank()) {
            this.email = email;
        }
        if (telefone != null && !telefone.isBlank()) {
            this.telefone = telefone;
        }
        this.atualizadoEm = quando;
    }

    /** Acrescenta o pet se ainda não existir (mesma origem + id de origem). */
    public boolean adicionarPet(PetResumo pet) {
        boolean existe = pets.stream().anyMatch(p -> p.getOrigem() == pet.getOrigem() && p.getIdOrigem().equals(pet.getIdOrigem()));
        if (!existe) {
            pets.add(pet);
        }
        return !existe;
    }

    public boolean unificada() {
        return vinculos.getTutorIdClinica() != null && vinculos.getClienteIdLifecare() != null;
    }

    public String getId() { return id; }
    public String getCpf() { return cpf; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getTelefone() { return telefone; }
    public Vinculos getVinculos() { return vinculos; }
    public List<PetResumo> getPets() { return pets; }
    public Credito getCredito() { return credito; }
    public void setCredito(Credito credito) { this.credito = credito; }
    public BigDecimal getLimiteCredito() { return limiteCredito; }
    public void setLimiteCredito(BigDecimal limiteCredito) { this.limiteCredito = limiteCredito; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
    public Long getVersao() { return versao; }

    /** Subdocumento com os ids da pessoa em cada unidade. */
    public static class Vinculos {
        private Integer tutorIdClinica;
        private String clienteIdLifecare;

        public Integer getTutorIdClinica() { return tutorIdClinica; }
        public void setTutorIdClinica(Integer tutorIdClinica) { this.tutorIdClinica = tutorIdClinica; }
        public String getClienteIdLifecare() { return clienteIdLifecare; }
        public void setClienteIdLifecare(String clienteIdLifecare) { this.clienteIdLifecare = clienteIdLifecare; }
    }

    /** Subdocumento: pet visto por alguma unidade. */
    public static class PetResumo {
        private String nome;
        private String especie;
        private Origem origem;
        private String idOrigem;

        public PetResumo() {
        }

        public PetResumo(String nome, String especie, Origem origem, String idOrigem) {
            this.nome = nome;
            this.especie = especie;
            this.origem = origem;
            this.idOrigem = idOrigem;
        }

        public String getNome() { return nome; }
        public String getEspecie() { return especie; }
        public Origem getOrigem() { return origem; }
        public String getIdOrigem() { return idOrigem; }
    }

    /** Subdocumento: situação de crédito no grupo. */
    public static class Credito {
        private StatusCredito status = StatusCredito.LIBERADO;
        private MotivoCredito motivo;
        private String observacao;
        private Instant alteradoEm;

        public Credito() {
        }

        public Credito(StatusCredito status, MotivoCredito motivo, String observacao, Instant alteradoEm) {
            this.status = status;
            this.motivo = motivo;
            this.observacao = observacao;
            this.alteradoEm = alteradoEm;
        }

        public StatusCredito getStatus() { return status; }
        public MotivoCredito getMotivo() { return motivo; }
        public String getObservacao() { return observacao; }
        public Instant getAlteradoEm() { return alteradoEm; }
    }
}
