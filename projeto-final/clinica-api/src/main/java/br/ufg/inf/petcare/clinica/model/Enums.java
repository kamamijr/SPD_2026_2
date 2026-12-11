package br.ufg.inf.petcare.clinica.model;

/** Enumerações do domínio da Clínica (gravadas como texto no SQLite). */
public final class Enums {

    private Enums() {
    }

    /** Situação financeira do tutor na Clínica. Pode ser alterada por comando do ERP. */
    public enum StatusFinanceiro { ADIMPLENTE, INADIMPLENTE }

    /** Categoria de um procedimento do catálogo. */
    public enum TipoProcedimento { CONSULTA, EXAME, VACINA, CIRURGIA, INTERNACAO }

    /** Ciclo de vida de um atendimento. */
    public enum StatusAtendimento { ABERTO, FATURADO }

    /** Situação de uma fatura. */
    public enum StatusFatura { ABERTA, PAGA }
}
