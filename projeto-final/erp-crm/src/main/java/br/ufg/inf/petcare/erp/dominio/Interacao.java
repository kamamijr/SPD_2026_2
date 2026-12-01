package br.ufg.inf.petcare.erp.dominio;

import br.ufg.inf.petcare.erp.dominio.Tipos.Origem;
import br.ufg.inf.petcare.erp.dominio.Tipos.TipoInteracao;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Registro na <b>linha do tempo do CRM</b> (coleção {@code interacoes}): cadastro, unificação,
 * atendimento, compra, pagamento, mudança de crédito. Quando nasce de um evento, o {@code _id} é o
 * próprio {@code eventId}: reprocessar o evento não duplica a interação.
 */
@Document(collection = "interacoes")
public class Interacao {

    @Id
    private String id;
    private String pessoaId;
    private Origem origem;
    private TipoInteracao tipo;
    private String descricao;
    private Instant quando;

    public Interacao() {
    }

    public Interacao(String id, String pessoaId, Origem origem, TipoInteracao tipo, String descricao, Instant quando) {
        this.id = id;
        this.pessoaId = pessoaId;
        this.origem = origem;
        this.tipo = tipo;
        this.descricao = descricao;
        this.quando = quando;
    }

    public String getId() { return id; }
    public String getPessoaId() { return pessoaId; }
    public Origem getOrigem() { return origem; }
    public TipoInteracao getTipo() { return tipo; }
    public String getDescricao() { return descricao; }
    public Instant getQuando() { return quando; }
}
