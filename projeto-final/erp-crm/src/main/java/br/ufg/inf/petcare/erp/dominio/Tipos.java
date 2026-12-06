package br.ufg.inf.petcare.erp.dominio;

/** Enumerações do domínio do ERP+CRM (gravadas como texto no MongoDB). */
public final class Tipos {

    private Tipos() {
    }

    /** Unidade de negócio de onde veio o dado. */
    public enum Origem { CLINICA, LIFECARE }

    public enum StatusCredito { LIBERADO, BLOQUEADO }

    /** AUTOMATICO: decidido pela regra de limite; MANUAL: decidido por alguém do financeiro. */
    public enum MotivoCredito { AUTOMATICO, MANUAL }

    public enum StatusTitulo { ABERTO, PAGO }

    /** Tipos de registro na linha do tempo do CRM. */
    public enum TipoInteracao { CADASTRO, UNIFICACAO, ATENDIMENTO, COMPRA, PAGAMENTO, CREDITO }
}
