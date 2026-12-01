package br.ufg.inf.petcare.clinica.servico;

/**
 * Conteúdo ({@code dados}) dos eventos publicados pela Clínica no stream
 * {@code petcare:eventos:clinica}, no formato <b>nativo</b> da Clínica: ids inteiros, dinheiro em
 * centavos ({@code long}), CPF formatado, datas ISO-8601 em texto.
 */
public final class EventosClinica {

    public static final String TUTOR_CADASTRADO = "TutorCadastrado";
    public static final String TUTOR_ATUALIZADO = "TutorAtualizado";
    public static final String ANIMAL_CADASTRADO = "AnimalCadastrado";
    public static final String FATURA_EMITIDA = "FaturaEmitida";
    public static final String FATURA_PAGA = "FaturaPaga";

    private EventosClinica() {
    }

    /** {@code TutorCadastrado} e {@code TutorAtualizado}. */
    public record TutorDados(int tutorId, String nome, String cpf, String telefone, String email,
                             String statusFinanceiro) {
    }

    /** {@code AnimalCadastrado}. */
    public record AnimalDados(int animalId, int tutorId, String nome, String especie, String raca,
                              String nascimento) {
    }

    /** {@code FaturaEmitida}: valor em centavos, vencimento {@code yyyy-MM-dd}. */
    public record FaturaEmitidaDados(int faturaId, int atendimentoId, int tutorId, long valorCentavos,
                                     String vencimento, String descricao) {
    }

    /** {@code FaturaPaga}. */
    public record FaturaPagaDados(int faturaId, int tutorId, String pagaEm) {
    }
}
