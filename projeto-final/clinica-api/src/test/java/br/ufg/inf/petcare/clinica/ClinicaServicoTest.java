package br.ufg.inf.petcare.clinica;

import br.ufg.inf.petcare.clinica.model.Animal;
import br.ufg.inf.petcare.clinica.model.Atendimento;
import br.ufg.inf.petcare.clinica.model.Enums.StatusAtendimento;
import br.ufg.inf.petcare.clinica.model.Enums.StatusFatura;
import br.ufg.inf.petcare.clinica.model.Enums.StatusFinanceiro;
import br.ufg.inf.petcare.clinica.model.Enums.TipoProcedimento;
import br.ufg.inf.petcare.clinica.model.Fatura;
import br.ufg.inf.petcare.clinica.model.Procedimento;
import br.ufg.inf.petcare.clinica.model.Tutor;
import br.ufg.inf.petcare.clinica.model.Veterinario;
import br.ufg.inf.petcare.clinica.persistencia.BancoClinica;
import br.ufg.inf.petcare.clinica.servico.ClinicaServico;
import br.ufg.inf.petcare.clinica.servico.ClinicaServico.ItemAtendimento;
import br.ufg.inf.petcare.clinica.servico.Excecoes.NaoEncontrado;
import br.ufg.inf.petcare.clinica.servico.Excecoes.RegraNegocio;
import br.ufg.inf.petcare.integracao.EventoIntegracao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Regras de negócio da Clínica e o outbox transacional. */
class ClinicaServicoTest {

    @TempDir
    Path pasta;

    BancoClinica banco;
    ClinicaServico servico;

    @BeforeEach
    void abrir() {
        banco = new BancoClinica(pasta.resolve("clinica.db").toString());
        servico = new ClinicaServico(banco);
    }

    @AfterEach
    void fechar() {
        banco.close();
    }

    private List<EventoIntegracao> eventos() throws SQLException {
        return banco.outbox.queryBuilder().orderBy("id", true).query().stream()
                .map(o -> EventoIntegracao.fromJson(o.getPayload())).toList();
    }

    private Atendimento atendimentoCom(List<ItemAtendimento> itens) {
        Tutor t = servico.cadastrarTutor("Maria Silva", "11122233344", "6299", "m@e.com");
        Animal a = servico.cadastrarAnimal(t.getId(), "Rex", "Cachorro", "SRD", "2021-03-01");
        Veterinario v = servico.cadastrarVeterinario("Dra. Ana", "GO-1");
        return servico.registrarAtendimento(a.getId(), v.getId(), "rotina", itens);
    }

    @Test
    void cadastrarTutorGravaTutorEEventoNoOutbox() throws SQLException {
        Tutor t = servico.cadastrarTutor("Maria Silva", "11122233344", "6299", "m@e.com");

        assertEquals("111.222.333-44", t.getCpf(), "a Clínica guarda o CPF formatado");
        List<EventoIntegracao> eventos = eventos();
        assertEquals(1, eventos.size());
        EventoIntegracao e = eventos.get(0);
        assertEquals("TutorCadastrado", e.tipo());
        assertEquals("CLINICA", e.origem());
        assertEquals(t.getId(), e.dados().get("tutorId").asInt());
        assertEquals("111.222.333-44", e.dados().get("cpf").asText());
        assertEquals(1, servico.outboxPendentes(10).size(), "fica pendente até o relay publicar");
    }

    @Test
    void cpfDuplicadoEmOutroFormatoERecusadoSemGerarEvento() throws SQLException {
        servico.cadastrarTutor("Maria", "111.222.333-44", null, null);

        assertThrows(RegraNegocio.class, () -> servico.cadastrarTutor("Maria 2", "11122233344", null, null));
        assertEquals(1, banco.tutores.countOf());
        assertEquals(1, eventos().size());
    }

    @Test
    void cpfInvalidoERecusado() {
        assertThrows(IllegalArgumentException.class, () -> servico.cadastrarTutor("X", "123", null, null));
    }

    @Test
    void atendimentoComProcedimentoInexistenteNaoGravaNada() throws SQLException {
        Procedimento consulta = servico.cadastrarProcedimento("CONS", "Consulta", TipoProcedimento.CONSULTA, 15000);

        assertThrows(NaoEncontrado.class,
                () -> atendimentoCom(List.of(new ItemAtendimento(consulta.getId(), 1), new ItemAtendimento(999, 1))));
        assertEquals(0, banco.atendimentos.countOf(), "rollback: o atendimento não ficou gravado");
        assertEquals(0, banco.itensAtendimento.countOf(), "rollback: nenhum item ficou gravado");
    }

    @Test
    void faturarSomaOsProcedimentosEmCentavosEPublicaFaturaEmitida() throws SQLException {
        Procedimento consulta = servico.cadastrarProcedimento("CONS", "Consulta", TipoProcedimento.CONSULTA, 15000);
        Procedimento vacina = servico.cadastrarProcedimento("V10", "Vacina V10", TipoProcedimento.VACINA, 8990);
        Atendimento at = atendimentoCom(List.of(new ItemAtendimento(consulta.getId(), 1),
                new ItemAtendimento(vacina.getId(), 2)));

        Fatura fatura = servico.faturar(at.getId(), 10);

        assertEquals(32980, fatura.getValorCentavos(), "15000 + 2 x 8990");
        assertEquals(LocalDate.now().plusDays(10).toString(), fatura.getVencimento());
        assertEquals(StatusAtendimento.FATURADO, servico.atendimento(at.getId()).getStatus());
        EventoIntegracao e = eventos().get(eventos().size() - 1);
        assertEquals("FaturaEmitida", e.tipo());
        assertTrue(e.dados().get("valorCentavos").isIntegralNumber(), "dinheiro da Clínica é inteiro em centavos");
        assertEquals(32980, e.dados().get("valorCentavos").asLong());
        assertEquals(at.getAnimal().getTutor().getId(), e.dados().get("tutorId").asInt());
        assertTrue(e.dados().get("descricao").asText().contains("2x Vacina V10"));
    }

    @Test
    void faturarDuasVezesERecusado() throws SQLException {
        Procedimento consulta = servico.cadastrarProcedimento("CONS", "Consulta", TipoProcedimento.CONSULTA, 15000);
        Atendimento at = atendimentoCom(List.of(new ItemAtendimento(consulta.getId(), 1)));
        servico.faturar(at.getId(), 30);

        assertThrows(RegraNegocio.class, () -> servico.faturar(at.getId(), 30));
        assertEquals(1, banco.faturas.countOf());
    }

    @Test
    void pagarFaturaPublicaFaturaPagaEPagarDeNovoERecusado() throws SQLException {
        Procedimento consulta = servico.cadastrarProcedimento("CONS", "Consulta", TipoProcedimento.CONSULTA, 15000);
        Atendimento at = atendimentoCom(List.of(new ItemAtendimento(consulta.getId(), 1)));
        Fatura f = servico.faturar(at.getId(), 30);

        Fatura paga = servico.pagarFatura(f.getId());

        assertEquals(StatusFatura.PAGA, paga.getStatus());
        assertNotNull(paga.getPagaEm());
        assertEquals("FaturaPaga", eventos().get(eventos().size() - 1).tipo());
        assertThrows(RegraNegocio.class, () -> servico.pagarFatura(f.getId()));
        assertEquals(1, servico.faturas(StatusFatura.PAGA).size());
        assertEquals(0, servico.faturas(StatusFatura.ABERTA).size());
    }

    @Test
    void comandoCreditoAlteradoMudaOStatusSemGerarEvento() throws SQLException {
        Tutor t = servico.cadastrarTutor("Maria", "111.222.333-44", null, null);
        long eventosAntes = banco.outbox.countOf();

        assertTrue(servico.aplicarCreditoAlterado("11122233344", true), "o ERP manda o CPF só com dígitos");
        assertEquals(StatusFinanceiro.INADIMPLENTE, servico.tutor(t.getId()).getStatusFinanceiro());
        assertTrue(servico.aplicarCreditoAlterado("11122233344", false));
        assertEquals(StatusFinanceiro.ADIMPLENTE, servico.tutor(t.getId()).getStatusFinanceiro());
        assertEquals(eventosAntes, banco.outbox.countOf(), "comando do ERP não volta como evento (anti-laço)");
        assertFalse(servico.aplicarCreditoAlterado("99988877766", true), "CPF que não é da Clínica é ignorado");
    }
}
