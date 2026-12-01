package br.ufg.inf.petcare.erp.canonico;

import br.ufg.inf.petcare.erp.canonico.Canonico.CompraCanonica;
import br.ufg.inf.petcare.erp.canonico.Canonico.PessoaCanonica;
import br.ufg.inf.petcare.erp.canonico.Canonico.PetCanonico;
import br.ufg.inf.petcare.erp.canonico.Canonico.QuitacaoCanonica;
import br.ufg.inf.petcare.erp.dominio.Tipos.Origem;
import br.ufg.inf.petcare.integracao.EventoIntegracao;
import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static br.ufg.inf.petcare.erp.canonico.TradutorClinica.opcional;
import static br.ufg.inf.petcare.erp.canonico.TradutorClinica.texto;

/**
 * <b>Message Translator</b> LifeCare &rarr; canônico. Converte os tipos do DynamoDB (via JSON do
 * backend Python): nome em mapa {@code {primeiro, sobrenome}} &rarr; nome completo, contato em
 * mapa &rarr; campos, pets em lista de mapas &rarr; pets canônicos, dinheiro em texto decimal
 * &rarr; BigDecimal, datas em epoch (ms) &rarr; Instant.
 */
public final class TradutorLifecare {

    private TradutorLifecare() {
    }

    /** {@code ClienteCadastrado} / {@code ClienteAtualizado}. */
    public static PessoaCanonica pessoa(EventoIntegracao e) {
        JsonNode d = e.dados();
        String clienteId = texto(d, "clienteId");
        JsonNode nome = d.path("nome");
        String nomeCompleto = (texto(nome, "primeiro") + " " + valorOuVazio(opcional(nome, "sobrenome"))).trim();
        JsonNode contato = d.path("contato");
        List<PetCanonico> pets = new ArrayList<>();
        for (JsonNode p : d.path("pets")) {
            String nomePet = texto(p, "nome");
            pets.add(new PetCanonico(Origem.LIFECARE, clienteId + ":" + nomePet.toLowerCase(Locale.ROOT), clienteId,
                    nomePet, opcional(p, "especie")));
        }
        return new PessoaCanonica(Origem.LIFECARE, clienteId, nomeCompleto, Canonico.cpf(texto(d, "cpf")),
                opcional(contato, "email"), opcional(contato, "telefone"), pets);
    }

    /** {@code PedidoRealizado}: total em texto decimal, data em epoch ms. */
    public static CompraCanonica compra(EventoIntegracao e) {
        JsonNode d = e.dados();
        BigDecimal total = new BigDecimal(texto(d, "total")).setScale(2, RoundingMode.UNNECESSARY);
        return new CompraCanonica(Origem.LIFECARE, texto(d, "clienteId"), texto(d, "pedidoId"), total,
                texto(d, "formaPagamento"), d.path("itens").size(), epoch(d, "criadoEm"));
    }

    /** {@code PedidoPago}. */
    public static QuitacaoCanonica quitacao(EventoIntegracao e) {
        JsonNode d = e.dados();
        return new QuitacaoCanonica(Origem.LIFECARE, "PEDIDO-" + texto(d, "pedidoId"), epoch(d, "pagoEm"));
    }

    private static Instant epoch(JsonNode d, String campo) {
        if (!d.path(campo).isIntegralNumber()) {
            throw new IllegalArgumentException("Data em epoch (ms) ausente: " + campo);
        }
        return Instant.ofEpochMilli(d.get(campo).asLong());
    }

    private static String valorOuVazio(String s) {
        return s == null ? "" : s;
    }
}
