package br.ufg.inf.petcare.clinica;

import br.ufg.inf.petcare.clinica.persistencia.BancoClinica;
import br.ufg.inf.petcare.clinica.servico.ClinicaServico;
import br.ufg.inf.petcare.clinica.servico.RelayOutbox;
import br.ufg.inf.petcare.integracao.EventoIntegracao;
import br.ufg.inf.petcare.integracao.Streams;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Relay do outbox com um publicador falso (sem Redis). */
class RelayOutboxTest {

    @TempDir
    Path pasta;

    BancoClinica banco;
    ClinicaServico servico;
    final List<String> publicados = new ArrayList<>();

    @BeforeEach
    void abrir() {
        banco = new BancoClinica(pasta.resolve("clinica.db").toString());
        servico = new ClinicaServico(banco);
        servico.cadastrarTutor("A", "11111111111", null, null);
        servico.cadastrarTutor("B", "22222222222", null, null);
        servico.cadastrarTutor("C", "33333333333", null, null);
    }

    @AfterEach
    void fechar() {
        banco.close();
    }

    @Test
    void publicaTodosOsPendentesEmOrdemEMarcaComoPublicados() {
        RelayOutbox relay = new RelayOutbox(servico, (stream, e) -> {
            assertEquals(Streams.EVENTOS_CLINICA, stream);
            publicados.add(e.dados().get("nome").asText());
            return "id-" + publicados.size();
        });

        assertEquals(3, relay.publicarPendentes(100));
        assertEquals(List.of("A", "B", "C"), publicados);
        assertTrue(servico.outboxPendentes(10).isEmpty());
        assertEquals("id-3", servico.outboxRecentes(1).get(0).getIdStream());
        assertEquals(0, relay.publicarPendentes(100), "nada é publicado duas vezes");
    }

    @Test
    void redisForaDoArMantemOsEventosPendentesEPublicaDepoisNaMesmaOrdem() {
        RelayOutbox quebrado = new RelayOutbox(servico, (stream, e) -> {
            throw new IllegalStateException("Redis fora do ar");
        });
        assertEquals(0, quebrado.publicarPendentes(100));
        assertEquals(3, servico.outboxPendentes(10).size(), "nada se perde");

        List<String> eventIds = new ArrayList<>();
        RelayOutbox ok = new RelayOutbox(servico, (stream, e) -> {
            eventIds.add(e.eventId());
            return "1-0";
        });
        assertEquals(3, ok.publicarPendentes(100));
        List<String> esperado = new ArrayList<>(servico.outboxRecentes(3).stream().map(o -> o.getEventId()).toList());
        java.util.Collections.reverse(esperado); // outboxRecentes vem do mais novo para o mais antigo
        assertEquals(esperado, eventIds);
    }

    @Test
    void payloadDoOutboxEUmEnvelopeValido() {
        String payload = servico.outboxPendentes(1).get(0).getPayload();

        EventoIntegracao e = EventoIntegracao.fromJson(payload);

        assertEquals("TutorCadastrado", e.tipo());
        assertEquals("111.111.111-11", e.dados().get("cpf").asText());
    }
}
