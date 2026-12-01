package br.ufg.inf.petcare.clinica;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** API REST da Clínica (Spring MVC), com banco SQLite temporário e integração desligada. */
@SpringBootTest
@AutoConfigureMockMvc
class ClinicaApiTest {

    @DynamicPropertySource
    static void propriedades(DynamicPropertyRegistry registro) throws IOException {
        Path banco = Files.createTempFile("clinica-api-teste", ".db");
        banco.toFile().deleteOnExit();
        registro.add("clinica.banco", banco::toString);
        registro.add("petcare.integracao.habilitada", () -> "false");
    }

    @Autowired
    MockMvc mvc;

    private int postarId(String url, String json) throws Exception {
        String corpo = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.id");
    }

    @Test
    void fluxoCompletoDoCadastroAteAFaturaPaga() throws Exception {
        int tutor = postarId("/api/tutores",
                "{\"nome\":\"Carlos Lima\",\"cpf\":\"44455566677\",\"telefone\":\"6291\",\"email\":\"c@e.com\"}");
        int animal = postarId("/api/tutores/" + tutor + "/animais",
                "{\"nome\":\"Thor\",\"especie\":\"Cachorro\",\"raca\":\"Labrador\",\"nascimento\":\"2020-05-10\"}");
        int vet = postarId("/api/veterinarios", "{\"nome\":\"Dr. Paulo\",\"crmv\":\"GO-777\"}");
        int cirurgia = postarId("/api/procedimentos",
                "{\"codigo\":\"CIR-CAST\",\"descricao\":\"Castração\",\"tipo\":\"CIRURGIA\",\"precoCentavos\":45000}");

        String atendimento = mvc.perform(post("/api/atendimentos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"animalId\":" + animal + ",\"veterinarioId\":" + vet
                                + ",\"observacoes\":\"pré-operatório ok\",\"itens\":[{\"procedimentoId\":" + cirurgia
                                + ",\"quantidade\":1}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalCentavos").value(45000))
                .andExpect(jsonPath("$.itens[0].descricao").value("Castração"))
                .andReturn().getResponse().getContentAsString();
        int atendimentoId = JsonPath.read(atendimento, "$.id");

        String fatura = mvc.perform(post("/api/atendimentos/" + atendimentoId + "/fatura")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"diasVencimento\":15}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valorCentavos").value(45000))
                .andExpect(jsonPath("$.status").value("ABERTA"))
                .andReturn().getResponse().getContentAsString();
        int faturaId = JsonPath.read(fatura, "$.id");

        mvc.perform(post("/api/faturas/" + faturaId + "/pagamento"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAGA"));

        mvc.perform(get("/api/outbox?limite=50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipo", hasItems("TutorCadastrado", "AnimalCadastrado", "FaturaEmitida", "FaturaPaga")));
    }

    @Test
    void cpfDuplicadoRetorna409() throws Exception {
        String json = "{\"nome\":\"Dup\",\"cpf\":\"12312312312\"}";
        postarId("/api/tutores", json);

        mvc.perform(post("/api/tutores").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void cpfInvalidoRetorna400() throws Exception {
        mvc.perform(post("/api/tutores").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"X\",\"cpf\":\"12\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tutorInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/tutores/987654")).andExpect(status().isNotFound());
    }

    @Test
    void faturarAtendimentoInexistenteRetorna404() throws Exception {
        mvc.perform(post("/api/atendimentos/424242/fatura")).andExpect(status().isNotFound());
    }
}
