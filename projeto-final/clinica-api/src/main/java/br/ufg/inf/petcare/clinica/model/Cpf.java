package br.ufg.inf.petcare.clinica.model;

/** Conversão entre CPF só com dígitos e o formato da Clínica ({@code 000.000.000-00}). */
public final class Cpf {

    private Cpf() {
    }

    /** @return os 11 dígitos; lança {@link IllegalArgumentException} se não houver 11 dígitos */
    public static String digitos(String cpf) {
        String d = cpf == null ? "" : cpf.replaceAll("\\D", "");
        if (d.length() != 11) {
            throw new IllegalArgumentException("CPF deve ter 11 dígitos: " + cpf);
        }
        return d;
    }

    /** @return o CPF no formato da Clínica, a partir de qualquer formato de entrada */
    public static String formatado(String cpf) {
        String d = digitos(cpf);
        return d.substring(0, 3) + "." + d.substring(3, 6) + "." + d.substring(6, 9) + "-" + d.substring(9);
    }
}
