package br.ufg.inf.petcare.integracao;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EventoIntegracaoTest {

    @Test
    void novoPreencheIdInstanteEVersao() {
        EventoIntegracao e = EventoIntegracao.novo("TutorCadastrado", Streams.ORIGEM_CLINICA, Map.of("tutorId", 7));

        assertEquals(36, e.eventId().length(), "eventId é um UUID");
        assertNotNull(e.ocorridoEm());
        assertEquals(1, e.versao());
        assertEquals(7, e.dados().get("tutorId").asInt());
        assertEquals("CLINICA:TutorCadastrado", e.rota());
    }

    @Test
    void jsonIdaEVoltaPreservaOsTiposDosDados() {
        EventoIntegracao original = EventoIntegracao.novo("PedidoRealizado", Streams.ORIGEM_LIFECARE,
                Map.of("total", "149.90", "criadoEm", 1765000000000L, "aPrazo", true));

        EventoIntegracao lido = EventoIntegracao.fromJson(original.toJson());

        assertEquals(original.eventId(), lido.eventId());
        assertTrue(lido.dados().get("total").isTextual(), "dinheiro da LifeCare chega como texto");
        assertTrue(lido.dados().get("criadoEm").isIntegralNumber(), "datas da LifeCare chegam como epoch");
        assertTrue(lido.dados().get("aPrazo").isBoolean());
    }

    @Test
    void jsonDoBackendPythonEAceito() {
        // formato exatamente como o lifecare-api (Python) escreve
        String json = "{\"eventId\":\"e1\",\"tipo\":\"ClienteCadastrado\",\"origem\":\"LIFECARE\",\"versao\":1,"
                + "\"ocorridoEm\":\"2026-12-07T10:00:00Z\",\"dados\":{\"clienteId\":\"abc\"}}";

        EventoIntegracao e = EventoIntegracao.fromJson(json);

        assertEquals("LIFECARE:ClienteCadastrado", e.rota());
    }

    @Test
    void envelopeInvalidoLancaIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> EventoIntegracao.fromJson("não é json"));
        assertThrows(IllegalArgumentException.class, () -> EventoIntegracao.fromJson("{\"tipo\":\"X\"}"));
    }
}
