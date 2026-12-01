package br.ufg.inf.petcare.integracao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

/**
 * Envelope comum a todas as mensagens trocadas entre Clínica, LifeCare e ERP+CRM
 * (<b>Event Message</b>, Hohpe &amp; Woolf). É o mesmo formato JSON escrito pelo backend Python.
 *
 * <pre>
 * { "eventId": "uuid", "tipo": "TutorCadastrado", "origem": "CLINICA", "versao": 1,
 *   "ocorridoEm": "2026-12-07T10:00:00Z", "dados": { ... formato nativo da origem ... } }
 * </pre>
 *
 * <p>O campo {@code dados} vai no <em>formato nativo</em> de quem publicou (centavos inteiros na
 * Clínica, decimal em texto e epoch na LifeCare). Quem converte para o modelo canônico é o ERP.</p>
 *
 * @param eventId    identificador único da mensagem (idempotência)
 * @param tipo       tipo do evento ou comando (ex.: {@code FaturaEmitida}, {@code CreditoAlterado})
 * @param origem     sistema que publicou: {@code CLINICA}, {@code LIFECARE} ou {@code ERP}
 * @param versao     versão do contrato do tipo
 * @param ocorridoEm instante ISO-8601 (UTC)
 * @param dados      conteúdo do evento
 */
public record EventoIntegracao(String eventId, String tipo, String origem, int versao,
                               String ocorridoEm, JsonNode dados) {

    /** ObjectMapper compartilhado (thread-safe após configurado). */
    public static final ObjectMapper JSON = new ObjectMapper();

    /** Cria um evento novo, com {@code eventId} aleatório e instante atual. */
    public static EventoIntegracao novo(String tipo, String origem, JsonNode dados) {
        return new EventoIntegracao(UUID.randomUUID().toString(), tipo, origem, 1, Instant.now().toString(), dados);
    }

    /** Cria um evento a partir de qualquer objeto serializável (record, Map...). */
    public static EventoIntegracao novo(String tipo, String origem, Object dados) {
        return novo(tipo, origem, JSON.valueToTree(dados));
    }

    public String toJson() {
        try {
            return JSON.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar evento " + tipo, e);
        }
    }

    /**
     * Lê e valida um envelope.
     *
     * @throws IllegalArgumentException se o JSON for inválido ou faltar campo obrigatório
     */
    public static EventoIntegracao fromJson(String json) {
        EventoIntegracao e;
        try {
            e = JSON.readValue(json, EventoIntegracao.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Envelope JSON inválido: " + ex.getOriginalMessage(), ex);
        }
        if (e.eventId() == null || e.tipo() == null || e.origem() == null || e.dados() == null) {
            throw new IllegalArgumentException("Envelope sem eventId/tipo/origem/dados: " + json);
        }
        return e;
    }

    /** Chave de roteamento {@code ORIGEM:Tipo}, usada pelo roteador do ERP. */
    public String rota() {
        return origem + ":" + tipo;
    }
}
