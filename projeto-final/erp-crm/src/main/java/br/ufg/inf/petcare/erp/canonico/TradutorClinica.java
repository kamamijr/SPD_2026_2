package br.ufg.inf.petcare.erp.canonico;

import br.ufg.inf.petcare.erp.canonico.Canonico.PessoaCanonica;
import br.ufg.inf.petcare.erp.canonico.Canonico.PetCanonico;
import br.ufg.inf.petcare.erp.canonico.Canonico.QuitacaoCanonica;
import br.ufg.inf.petcare.erp.canonico.Canonico.TituloCanonico;
import br.ufg.inf.petcare.erp.dominio.Tipos.Origem;
import br.ufg.inf.petcare.integracao.EventoIntegracao;
import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * <b>Message Translator</b> Clínica &rarr; canônico. Converte os tipos do modelo relacional:
 * id inteiro &rarr; texto, CPF formatado &rarr; dígitos, centavos (long) &rarr; BigDecimal,
 * datas ISO em texto &rarr; LocalDate/Instant.
 */
public final class TradutorClinica {

    private TradutorClinica() {
    }

    /** {@code TutorCadastrado} / {@code TutorAtualizado}. */
    public static PessoaCanonica pessoa(EventoIntegracao e) {
        JsonNode d = e.dados();
        return new PessoaCanonica(Origem.CLINICA, String.valueOf(inteiro(d, "tutorId")), texto(d, "nome"),
                Canonico.cpf(texto(d, "cpf")), opcional(d, "email"), opcional(d, "telefone"), List.of());
    }

    /** {@code AnimalCadastrado}. */
    public static PetCanonico pet(EventoIntegracao e) {
        JsonNode d = e.dados();
        return new PetCanonico(Origem.CLINICA, String.valueOf(inteiro(d, "animalId")),
                String.valueOf(inteiro(d, "tutorId")), texto(d, "nome"), texto(d, "especie"));
    }

    /** {@code FaturaEmitida}: centavos &rarr; reais com 2 casas. */
    public static TituloCanonico titulo(EventoIntegracao e) {
        JsonNode d = e.dados();
        if (!d.path("valorCentavos").isIntegralNumber()) {
            throw new IllegalArgumentException("FaturaEmitida sem valorCentavos inteiro");
        }
        BigDecimal valor = BigDecimal.valueOf(d.get("valorCentavos").asLong(), 2);
        return new TituloCanonico(Origem.CLINICA, "FATURA-" + inteiro(d, "faturaId"),
                String.valueOf(inteiro(d, "tutorId")), valor, LocalDate.parse(texto(d, "vencimento")),
                "Clínica: " + opcional(d, "descricao"), Instant.parse(e.ocorridoEm()));
    }

    /** {@code FaturaPaga}. */
    public static QuitacaoCanonica quitacao(EventoIntegracao e) {
        JsonNode d = e.dados();
        return new QuitacaoCanonica(Origem.CLINICA, "FATURA-" + inteiro(d, "faturaId"), Instant.parse(texto(d, "pagaEm")));
    }

    static int inteiro(JsonNode d, String campo) {
        if (!d.path(campo).isInt()) {
            throw new IllegalArgumentException("Campo inteiro obrigatório ausente: " + campo);
        }
        return d.get(campo).asInt();
    }

    static String texto(JsonNode d, String campo) {
        String v = opcional(d, campo);
        if (v == null || v.isBlank()) {
            throw new IllegalArgumentException("Campo obrigatório ausente: " + campo);
        }
        return v;
    }

    static String opcional(JsonNode d, String campo) {
        JsonNode n = d.get(campo);
        return n == null || n.isNull() ? null : n.asText();
    }
}
