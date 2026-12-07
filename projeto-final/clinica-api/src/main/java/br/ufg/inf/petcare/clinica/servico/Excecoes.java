package br.ufg.inf.petcare.clinica.servico;

/** Exceções de negócio da Clínica (traduzidas para HTTP em {@code ApiErros}). */
public final class Excecoes {

    private Excecoes() {
    }

    /** Recurso inexistente (HTTP 404). */
    public static class NaoEncontrado extends RuntimeException {
        public NaoEncontrado(String mensagem) {
            super(mensagem);
        }
    }

    /** Regra de negócio violada, ex.: CPF duplicado, fatura já emitida (HTTP 409). */
    public static class RegraNegocio extends RuntimeException {
        public RegraNegocio(String mensagem) {
            super(mensagem);
        }
    }
}
