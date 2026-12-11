package br.ufg.inf.petcare.clinica;

import br.ufg.inf.petcare.clinica.model.Animal;
import br.ufg.inf.petcare.clinica.model.Atendimento;
import br.ufg.inf.petcare.clinica.model.AtendimentoProcedimento;
import br.ufg.inf.petcare.clinica.model.Enums.TipoProcedimento;
import br.ufg.inf.petcare.clinica.model.Fatura;
import br.ufg.inf.petcare.clinica.model.Procedimento;
import br.ufg.inf.petcare.clinica.model.Tutor;
import br.ufg.inf.petcare.clinica.model.Veterinario;
import br.ufg.inf.petcare.clinica.persistencia.BancoClinica;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Mapeamento ORM (ORMLite + SQLite) e as relações 1:N, N:M e 1:1 do modelo da Clínica. */
class ModeloRelacionalTest {

    @TempDir
    Path pasta;

    BancoClinica banco;
    Tutor tutor;
    Animal rex;
    Veterinario vet;
    Procedimento consulta;
    Procedimento vacina;

    @BeforeEach
    void preparar() throws SQLException {
        banco = new BancoClinica(pasta.resolve("clinica.db").toString());
        tutor = new Tutor("Maria", "111.222.333-44", "6299", "m@e.com", "2026-12-07T10:00:00Z");
        banco.tutores.create(tutor);
        rex = new Animal("Rex", "Cachorro", "Vira-lata", "2021-03-01", tutor);
        banco.animais.create(rex);
        vet = new Veterinario("Dra. Ana", "GO-1234");
        banco.veterinarios.create(vet);
        consulta = new Procedimento("CONS", "Consulta", TipoProcedimento.CONSULTA, 15000);
        vacina = new Procedimento("V10", "Vacina V10", TipoProcedimento.VACINA, 8990);
        banco.procedimentos.create(consulta);
        banco.procedimentos.create(vacina);
    }

    @AfterEach
    void fechar() {
        banco.close();
    }

    private Atendimento novoAtendimento() throws SQLException {
        Atendimento a = new Atendimento(rex, vet, "2026-12-07T10:00:00Z", null);
        banco.atendimentos.create(a);
        return a;
    }

    @Test
    void umTutorTemVariosAnimais_1paraN() throws SQLException {
        banco.animais.create(new Animal("Mimi", "Gato", "Siamês", null, tutor));

        List<Animal> doTutor = banco.animais.queryForEq("tutor_id", tutor.getId());

        assertEquals(2, doTutor.size());
        assertEquals("Maria", doTutor.get(0).getTutor().getNome(), "foreignAutoRefresh carrega o tutor");
    }

    @Test
    void atendimentoEProcedimento_NparaM() throws SQLException {
        Atendimento a1 = novoAtendimento();
        Atendimento a2 = novoAtendimento();
        banco.itensAtendimento.create(new AtendimentoProcedimento(a1, consulta, 1));
        banco.itensAtendimento.create(new AtendimentoProcedimento(a1, vacina, 2));
        banco.itensAtendimento.create(new AtendimentoProcedimento(a2, consulta, 1));

        assertEquals(2, banco.itensAtendimento.queryForEq("atendimento_id", a1.getId()).size(),
                "um atendimento tem vários procedimentos");
        assertEquals(2, banco.itensAtendimento.queryForEq("procedimento_id", consulta.getId()).size(),
                "um procedimento aparece em vários atendimentos");
    }

    @Test
    void mesmoProcedimentoDuasVezesNoMesmoAtendimentoERecusado() throws SQLException {
        Atendimento a1 = novoAtendimento();
        banco.itensAtendimento.create(new AtendimentoProcedimento(a1, consulta, 1));

        assertThrows(SQLException.class,
                () -> banco.itensAtendimento.create(new AtendimentoProcedimento(a1, consulta, 3)),
                "uniqueCombo (atendimento_id, procedimento_id)");
    }

    @Test
    void precoDoItemECopiadoDoCatalogo() throws SQLException {
        Atendimento a1 = novoAtendimento();
        AtendimentoProcedimento item = new AtendimentoProcedimento(a1, vacina, 2);
        banco.itensAtendimento.create(item);

        assertEquals(8990, item.getPrecoUnitarioCentavos());
        assertEquals(17980, item.subtotalCentavos());
    }

    @Test
    void faturaEAtendimento_1para1() throws SQLException {
        Atendimento a1 = novoAtendimento();
        banco.faturas.create(new Fatura(a1, 15000, "2026-12-30", "2026-12-07T10:00:00Z"));

        assertThrows(SQLException.class,
                () -> banco.faturas.create(new Fatura(a1, 1, "2026-12-30", "2026-12-07T10:00:00Z")),
                "atendimento_id é UNIQUE na tabela fatura");
        Fatura lida = banco.faturas.queryForEq("atendimento_id", a1.getId()).get(0);
        assertEquals(rex.getId(), lida.getAtendimento().getAnimal().getId());
    }

    @Test
    void cpfEUnicoNoBanco() {
        assertThrows(SQLException.class,
                () -> banco.tutores.create(new Tutor("Outra", "111.222.333-44", null, null, "x")));
    }
}
