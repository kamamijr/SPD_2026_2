package br.ufg.inf.petcare.erp.dominio;

import br.ufg.inf.petcare.erp.dominio.Tipos.Origem;
import br.ufg.inf.petcare.erp.dominio.Tipos.StatusTitulo;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Título do <b>contas a receber consolidado</b> (coleção {@code titulos}): faturas da Clínica e
 * compras a prazo da LifeCare no mesmo lugar. O valor é {@code Decimal128} (dinheiro exato) e o
 * par (origem, documento) é único: o mesmo evento nunca gera dois títulos.
 */
@Document(collection = "titulos")
public class Titulo {

    @Id
    private String id;
    private String pessoaId;
    private Origem origem;
    /** Documento na origem: {@code FATURA-12} ou {@code PEDIDO-<uuid>}. */
    private String documento;
    private String descricao;

    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal valor;

    private LocalDate vencimento;
    private StatusTitulo status = StatusTitulo.ABERTO;
    private Instant emitidoEm;
    private Instant pagoEm;

    public Titulo() {
    }

    public Titulo(String pessoaId, Origem origem, String documento, String descricao, BigDecimal valor,
                  LocalDate vencimento, Instant emitidoEm) {
        this.pessoaId = pessoaId;
        this.origem = origem;
        this.documento = documento;
        this.descricao = descricao;
        this.valor = valor;
        this.vencimento = vencimento;
        this.emitidoEm = emitidoEm;
    }

    public void quitar(Instant quando) {
        this.status = StatusTitulo.PAGO;
        this.pagoEm = quando;
    }

    public String getId() { return id; }
    public String getPessoaId() { return pessoaId; }
    public Origem getOrigem() { return origem; }
    public String getDocumento() { return documento; }
    public String getDescricao() { return descricao; }
    public BigDecimal getValor() { return valor; }
    public LocalDate getVencimento() { return vencimento; }
    public StatusTitulo getStatus() { return status; }
    public Instant getEmitidoEm() { return emitidoEm; }
    public Instant getPagoEm() { return pagoEm; }
}
