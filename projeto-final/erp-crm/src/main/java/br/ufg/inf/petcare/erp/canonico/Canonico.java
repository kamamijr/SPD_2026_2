package br.ufg.inf.petcare.erp.canonico;

import br.ufg.inf.petcare.erp.dominio.Tipos.Origem;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * <b>Modelo de Dados Canônico</b> das mensagens: o que os tradutores produzem a partir do formato
 * nativo de cada unidade, já com tipos normalizados. O resto do ERP só conhece estes tipos.
 *
 * <table>
 *   <caption>Conversão de tipos para o modelo canônico</caption>
 *   <tr><th>Conceito</th><th>Clínica (nativo)</th><th>LifeCare (nativo)</th><th>Canônico</th></tr>
 *   <tr><td>id da pessoa</td><td>int</td><td>UUID texto</td><td>String {@code idOrigem}</td></tr>
 *   <tr><td>CPF</td><td>"111.222.333-44"</td><td>"11122233344"</td><td>só dígitos</td></tr>
 *   <tr><td>nome</td><td>nome</td><td>{primeiro, sobrenome}</td><td>nome completo</td></tr>
 *   <tr><td>dinheiro</td><td>long centavos</td><td>texto decimal "149.90"</td><td>BigDecimal escala 2</td></tr>
 *   <tr><td>datas</td><td>texto ISO-8601</td><td>epoch em ms</td><td>Instant / LocalDate</td></tr>
 * </table>
 */
public final class Canonico {

    private Canonico() {
    }

    /** Pessoa vista por uma unidade. */
    public record PessoaCanonica(Origem origem, String idOrigem, String nome, String cpf, String email,
                                 String telefone, List<PetCanonico> pets) {
    }

    /** Pet visto por uma unidade; {@code idOrigemTutor} aponta para a pessoa naquela unidade. */
    public record PetCanonico(Origem origem, String idOrigemPet, String idOrigemTutor, String nome, String especie) {
    }

    /** Algo a receber: fatura da Clínica ou compra a prazo da LifeCare. */
    public record TituloCanonico(Origem origem, String documento, String idOrigemPessoa, BigDecimal valor,
                                 LocalDate vencimento, String descricao, Instant quando) {
    }

    /** Pagamento de um título já registrado. */
    public record QuitacaoCanonica(Origem origem, String documento, Instant quando) {
    }

    /** Compra na LifeCare (qualquer forma de pagamento). */
    public record CompraCanonica(Origem origem, String idOrigemPessoa, String pedidoId, BigDecimal total,
                                 String formaPagamento, int quantidadeItens, Instant quando) {
        public boolean aPrazo() {
            return "A_PRAZO".equals(formaPagamento);
        }
    }

    /** CPF só com dígitos (11), qualquer que seja o formato de entrada. */
    public static String cpf(String valor) {
        String d = valor == null ? "" : valor.replaceAll("\\D", "");
        if (d.length() != 11) {
            throw new IllegalArgumentException("CPF inválido no evento: " + valor);
        }
        return d;
    }
}
