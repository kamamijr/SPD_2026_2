package br.ufg.inf.petcare.integracao;

/**
 * Nomes dos Redis Streams (canais duráveis) e dos grupos de consumidores.
 *
 * <pre>
 *  Clínica  ──XADD──▶ petcare:eventos:clinica  ──XREADGROUP (erp-crm)──▶ ERP+CRM
 *  LifeCare ──XADD──▶ petcare:eventos:lifecare ──XREADGROUP (erp-crm)──▶ ERP+CRM
 *  ERP+CRM  ──XADD──▶ petcare:comandos ──XREADGROUP (clinica)──▶ Clínica
 *                                      └─XREADGROUP (lifecare)─▶ LifeCare
 *  falhas repetidas ──XADD──▶ petcare:dlq
 * </pre>
 */
public final class Streams {

    public static final String EVENTOS_CLINICA = "petcare:eventos:clinica";
    public static final String EVENTOS_LIFECARE = "petcare:eventos:lifecare";
    public static final String COMANDOS = "petcare:comandos";
    public static final String DLQ = "petcare:dlq";

    /** Campo do stream que carrega o envelope JSON. */
    public static final String CAMPO_EVENTO = "evento";

    public static final String GRUPO_ERP = "erp-crm";
    public static final String GRUPO_CLINICA = "clinica";
    public static final String GRUPO_LIFECARE = "lifecare";

    public static final String ORIGEM_CLINICA = "CLINICA";
    public static final String ORIGEM_LIFECARE = "LIFECARE";
    public static final String ORIGEM_ERP = "ERP";

    private Streams() {
    }
}
