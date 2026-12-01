package br.ufg.inf.petcare.clinica.servico;

import br.ufg.inf.petcare.clinica.model.Animal;
import br.ufg.inf.petcare.clinica.model.Atendimento;
import br.ufg.inf.petcare.clinica.model.AtendimentoProcedimento;
import br.ufg.inf.petcare.clinica.model.Cpf;
import br.ufg.inf.petcare.clinica.model.Enums.StatusAtendimento;
import br.ufg.inf.petcare.clinica.model.Enums.StatusFatura;
import br.ufg.inf.petcare.clinica.model.Enums.StatusFinanceiro;
import br.ufg.inf.petcare.clinica.model.Enums.TipoProcedimento;
import br.ufg.inf.petcare.clinica.model.Fatura;
import br.ufg.inf.petcare.clinica.model.OutboxEvento;
import br.ufg.inf.petcare.clinica.model.Procedimento;
import br.ufg.inf.petcare.clinica.model.Tutor;
import br.ufg.inf.petcare.clinica.model.Veterinario;
import br.ufg.inf.petcare.clinica.persistencia.BancoClinica;
import br.ufg.inf.petcare.clinica.servico.Excecoes.NaoEncontrado;
import br.ufg.inf.petcare.clinica.servico.Excecoes.RegraNegocio;
import br.ufg.inf.petcare.integracao.EventoIntegracao;
import br.ufg.inf.petcare.integracao.Streams;
import com.j256.ormlite.stmt.QueryBuilder;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Regras de negócio da Clínica. Toda escrita que interessa ao grupo grava, <b>na mesma
 * transação</b>, um registro no outbox ({@link OutboxEvento}); o {@link RelayOutbox} publica depois.
 *
 * <p>Os métodos são {@code synchronized}: o SQLite aceita um escritor por vez, e serializar no
 * serviço evita erros de "database is locked" entre requisições HTTP, relay e consumidor.</p>
 */
@Service
public class ClinicaServico {

    /** Item de um novo atendimento (relação N:M com Procedimento). */
    public record ItemAtendimento(int procedimentoId, int quantidade) {
    }

    private final BancoClinica banco;

    public ClinicaServico(BancoClinica banco) {
        this.banco = banco;
    }

    // ---------------------------------------------------------------- tutores e animais

    public synchronized Tutor cadastrarTutor(String nome, String cpf, String telefone, String email) {
        exigir(nome, "nome");
        String cpfClinica = Cpf.formatado(cpf);
        return banco.emTransacao(() -> {
            if (!banco.tutores.queryForEq("cpf", cpfClinica).isEmpty()) {
                throw new RegraNegocio("CPF já cadastrado na Clínica: " + cpfClinica);
            }
            Tutor tutor = new Tutor(nome.trim(), cpfClinica, telefone, email, Instant.now().toString());
            banco.tutores.create(tutor);
            registrarEvento(EventosClinica.TUTOR_CADASTRADO, dadosTutor(tutor));
            return tutor;
        });
    }

    public synchronized Tutor atualizarTutor(int id, String nome, String telefone, String email) {
        return banco.emTransacao(() -> {
            Tutor tutor = tutorExistente(id);
            if (nome != null && !nome.isBlank()) {
                tutor.setNome(nome.trim());
            }
            if (telefone != null) {
                tutor.setTelefone(telefone);
            }
            if (email != null) {
                tutor.setEmail(email);
            }
            banco.tutores.update(tutor);
            registrarEvento(EventosClinica.TUTOR_ATUALIZADO, dadosTutor(tutor));
            return tutor;
        });
    }

    public synchronized Animal cadastrarAnimal(int tutorId, String nome, String especie, String raca, String nascimento) {
        exigir(nome, "nome");
        exigir(especie, "especie");
        if (nascimento != null && !nascimento.isBlank()) {
            LocalDate.parse(nascimento); // valida yyyy-MM-dd (DateTimeParseException -> 400)
        }
        return banco.emTransacao(() -> {
            Tutor tutor = tutorExistente(tutorId);
            Animal animal = new Animal(nome.trim(), especie.trim(), raca, nascimento, tutor);
            banco.animais.create(animal);
            registrarEvento(EventosClinica.ANIMAL_CADASTRADO, new EventosClinica.AnimalDados(
                    animal.getId(), tutor.getId(), animal.getNome(), animal.getEspecie(), raca, nascimento));
            return animal;
        });
    }

    // ---------------------------------------------------------------- catálogo (sem eventos)

    public synchronized Veterinario cadastrarVeterinario(String nome, String crmv) {
        exigir(nome, "nome");
        exigir(crmv, "crmv");
        return banco.emTransacao(() -> {
            if (!banco.veterinarios.queryForEq("crmv", crmv).isEmpty()) {
                throw new RegraNegocio("CRMV já cadastrado: " + crmv);
            }
            Veterinario v = new Veterinario(nome.trim(), crmv);
            banco.veterinarios.create(v);
            return v;
        });
    }

    public synchronized Procedimento cadastrarProcedimento(String codigo, String descricao, TipoProcedimento tipo,
                                                           long precoCentavos) {
        exigir(codigo, "codigo");
        exigir(descricao, "descricao");
        if (tipo == null) {
            throw new IllegalArgumentException("tipo é obrigatório");
        }
        if (precoCentavos < 0) {
            throw new IllegalArgumentException("precoCentavos não pode ser negativo");
        }
        return banco.emTransacao(() -> {
            if (!banco.procedimentos.queryForEq("codigo", codigo).isEmpty()) {
                throw new RegraNegocio("Código de procedimento já cadastrado: " + codigo);
            }
            Procedimento p = new Procedimento(codigo, descricao.trim(), tipo, precoCentavos);
            banco.procedimentos.create(p);
            return p;
        });
    }

    // ---------------------------------------------------------------- atendimento e faturamento

    /**
     * Registra o atendimento e seus procedimentos (N:M) numa única transação: se qualquer
     * procedimento não existir, nada é gravado.
     */
    public synchronized Atendimento registrarAtendimento(int animalId, int veterinarioId, String observacoes,
                                                         List<ItemAtendimento> itens) {
        if (itens == null || itens.isEmpty()) {
            throw new IllegalArgumentException("O atendimento precisa de ao menos um procedimento");
        }
        return banco.emTransacao(() -> {
            Animal animal = existente(banco.animais.queryForId(animalId), "Animal", animalId);
            Veterinario vet = existente(banco.veterinarios.queryForId(veterinarioId), "Veterinário", veterinarioId);
            Atendimento atendimento = new Atendimento(animal, vet, Instant.now().toString(), observacoes);
            banco.atendimentos.create(atendimento);
            for (ItemAtendimento item : itens) {
                Procedimento p = existente(banco.procedimentos.queryForId(item.procedimentoId()),
                        "Procedimento", item.procedimentoId());
                if (item.quantidade() <= 0) {
                    throw new IllegalArgumentException("quantidade deve ser positiva");
                }
                banco.itensAtendimento.create(new AtendimentoProcedimento(atendimento, p, item.quantidade()));
            }
            return atendimento;
        });
    }

    /** Emite a fatura (1:1) somando os procedimentos e publica {@code FaturaEmitida}. */
    public synchronized Fatura faturar(int atendimentoId, int diasVencimento) {
        if (diasVencimento < 0) {
            throw new IllegalArgumentException("diasVencimento não pode ser negativo");
        }
        return banco.emTransacao(() -> {
            Atendimento atendimento = existente(banco.atendimentos.queryForId(atendimentoId), "Atendimento", atendimentoId);
            if (!banco.faturas.queryForEq("atendimento_id", atendimentoId).isEmpty()) {
                throw new RegraNegocio("Atendimento " + atendimentoId + " já foi faturado");
            }
            List<AtendimentoProcedimento> itens = banco.itensAtendimento.queryForEq("atendimento_id", atendimentoId);
            long total = itens.stream().mapToLong(AtendimentoProcedimento::subtotalCentavos).sum();
            String vencimento = LocalDate.now().plusDays(diasVencimento).toString();
            Fatura fatura = new Fatura(atendimento, total, vencimento, Instant.now().toString());
            banco.faturas.create(fatura);
            atendimento.setStatus(StatusAtendimento.FATURADO);
            banco.atendimentos.update(atendimento);
            String descricao = itens.stream()
                    .map(i -> i.getQuantidade() + "x " + i.getProcedimento().getDescricao())
                    .collect(Collectors.joining(", "));
            registrarEvento(EventosClinica.FATURA_EMITIDA, new EventosClinica.FaturaEmitidaDados(
                    fatura.getId(), atendimentoId, atendimento.getAnimal().getTutor().getId(), total, vencimento, descricao));
            return fatura;
        });
    }

    public synchronized Fatura pagarFatura(int faturaId) {
        return banco.emTransacao(() -> {
            Fatura fatura = existente(banco.faturas.queryForId(faturaId), "Fatura", faturaId);
            if (fatura.getStatus() == StatusFatura.PAGA) {
                throw new RegraNegocio("Fatura " + faturaId + " já está paga");
            }
            fatura.setStatus(StatusFatura.PAGA);
            fatura.setPagaEm(Instant.now().toString());
            banco.faturas.update(fatura);
            int tutorId = fatura.getAtendimento().getAnimal().getTutor().getId();
            registrarEvento(EventosClinica.FATURA_PAGA,
                    new EventosClinica.FaturaPagaDados(faturaId, tutorId, fatura.getPagaEm()));
            return fatura;
        });
    }

    // ---------------------------------------------------------------- comando vindo do ERP

    /**
     * Aplica o comando {@code CreditoAlterado} do ERP: bloqueado &rarr; INADIMPLENTE. Não grava
     * outbox (a mudança veio do ERP; publicar de volta criaria um laço).
     *
     * @return {@code false} se a pessoa não é cliente da Clínica (comando ignorado)
     */
    public synchronized boolean aplicarCreditoAlterado(String cpf, boolean bloqueado) {
        String cpfClinica = Cpf.formatado(cpf);
        return banco.emTransacao(() -> {
            List<Tutor> encontrados = banco.tutores.queryForEq("cpf", cpfClinica);
            if (encontrados.isEmpty()) {
                return false;
            }
            Tutor tutor = encontrados.get(0);
            tutor.setStatusFinanceiro(bloqueado ? StatusFinanceiro.INADIMPLENTE : StatusFinanceiro.ADIMPLENTE);
            banco.tutores.update(tutor);
            return true;
        });
    }

    // ---------------------------------------------------------------- consultas

    public synchronized Tutor tutor(int id) {
        return banco.emTransacao(() -> tutorExistente(id));
    }

    public synchronized List<Tutor> tutores() {
        return banco.emTransacao(() -> banco.tutores.queryBuilder().orderBy("id", true).query());
    }

    public synchronized List<Animal> animaisDoTutor(int tutorId) {
        return banco.emTransacao(() -> {
            tutorExistente(tutorId);
            return banco.animais.queryForEq("tutor_id", tutorId);
        });
    }

    public synchronized List<Veterinario> veterinarios() {
        return banco.emTransacao(banco.veterinarios::queryForAll);
    }

    public synchronized List<Procedimento> procedimentos() {
        return banco.emTransacao(banco.procedimentos::queryForAll);
    }

    public synchronized Atendimento atendimento(int id) {
        return banco.emTransacao(() -> existente(banco.atendimentos.queryForId(id), "Atendimento", id));
    }

    public synchronized List<AtendimentoProcedimento> itensDoAtendimento(int atendimentoId) {
        return banco.emTransacao(() -> banco.itensAtendimento.queryForEq("atendimento_id", atendimentoId));
    }

    public synchronized List<Fatura> faturas(StatusFatura status) {
        return banco.emTransacao(() -> {
            QueryBuilder<Fatura, Integer> qb = banco.faturas.queryBuilder().orderBy("id", true);
            if (status != null) {
                qb.where().eq("status", status);
            }
            return qb.query();
        });
    }

    // ---------------------------------------------------------------- outbox

    public synchronized List<OutboxEvento> outboxPendentes(int max) {
        return banco.emTransacao(() -> {
            QueryBuilder<OutboxEvento, Long> qb = banco.outbox.queryBuilder();
            qb.where().isNull("publicadoEm");
            return qb.orderBy("id", true).limit((long) max).query();
        });
    }

    public synchronized List<OutboxEvento> outboxRecentes(int limite) {
        return banco.emTransacao(() -> banco.outbox.queryBuilder().orderBy("id", false).limit((long) limite).query());
    }

    public synchronized void marcarPublicado(OutboxEvento evento, String idStream) {
        banco.emTransacao(() -> {
            evento.marcarPublicado(Instant.now().toString(), idStream);
            return banco.outbox.update(evento);
        });
    }

    // ---------------------------------------------------------------- auxiliares

    private void registrarEvento(String tipo, Object dados) throws SQLException {
        EventoIntegracao evento = EventoIntegracao.novo(tipo, Streams.ORIGEM_CLINICA, dados);
        banco.outbox.create(new OutboxEvento(evento.eventId(), tipo, evento.toJson(), Instant.now().toString()));
    }

    private static EventosClinica.TutorDados dadosTutor(Tutor t) {
        return new EventosClinica.TutorDados(t.getId(), t.getNome(), t.getCpf(), t.getTelefone(), t.getEmail(),
                t.getStatusFinanceiro().name());
    }

    private Tutor tutorExistente(int id) throws SQLException {
        return existente(banco.tutores.queryForId(id), "Tutor", id);
    }

    private static <T> T existente(T valor, String entidade, int id) {
        if (valor == null) {
            throw new NaoEncontrado(entidade + " " + id + " não encontrado");
        }
        return valor;
    }

    private static void exigir(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " é obrigatório");
        }
    }
}
