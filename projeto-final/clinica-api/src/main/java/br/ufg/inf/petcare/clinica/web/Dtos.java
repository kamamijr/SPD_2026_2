package br.ufg.inf.petcare.clinica.web;

import br.ufg.inf.petcare.clinica.model.Animal;
import br.ufg.inf.petcare.clinica.model.Atendimento;
import br.ufg.inf.petcare.clinica.model.AtendimentoProcedimento;
import br.ufg.inf.petcare.clinica.model.Fatura;
import br.ufg.inf.petcare.clinica.model.OutboxEvento;
import br.ufg.inf.petcare.clinica.model.Procedimento;
import br.ufg.inf.petcare.clinica.model.Tutor;
import br.ufg.inf.petcare.clinica.model.Veterinario;
import br.ufg.inf.petcare.clinica.servico.ClinicaServico.ItemAtendimento;

import java.util.List;

/** Corpos JSON de entrada e saída da API da Clínica. */
public final class Dtos {

    private Dtos() {
    }

    // ------------------------------------------------------------- entrada
    public record NovoTutor(String nome, String cpf, String telefone, String email) { }
    public record AtualizaTutor(String nome, String telefone, String email) { }
    public record NovoAnimal(String nome, String especie, String raca, String nascimento) { }
    public record NovoVeterinario(String nome, String crmv) { }
    public record NovoProcedimento(String codigo, String descricao, String tipo, long precoCentavos) { }
    public record NovoAtendimento(int animalId, int veterinarioId, String observacoes, List<ItemAtendimento> itens) { }
    public record NovaFatura(Integer diasVencimento) { }

    // ------------------------------------------------------------- saída
    public record TutorDto(int id, String nome, String cpf, String telefone, String email,
                           String statusFinanceiro, String criadoEm) {
        static TutorDto de(Tutor t) {
            return new TutorDto(t.getId(), t.getNome(), t.getCpf(), t.getTelefone(), t.getEmail(),
                    t.getStatusFinanceiro().name(), t.getCriadoEm());
        }
    }

    public record AnimalDto(int id, int tutorId, String nome, String especie, String raca, String nascimento) {
        static AnimalDto de(Animal a) {
            return new AnimalDto(a.getId(), a.getTutor().getId(), a.getNome(), a.getEspecie(), a.getRaca(), a.getNascimento());
        }
    }

    public record VeterinarioDto(int id, String nome, String crmv) {
        static VeterinarioDto de(Veterinario v) {
            return new VeterinarioDto(v.getId(), v.getNome(), v.getCrmv());
        }
    }

    public record ProcedimentoDto(int id, String codigo, String descricao, String tipo, long precoCentavos) {
        static ProcedimentoDto de(Procedimento p) {
            return new ProcedimentoDto(p.getId(), p.getCodigo(), p.getDescricao(), p.getTipo().name(), p.getPrecoCentavos());
        }
    }

    public record ItemDto(int procedimentoId, String codigo, String descricao, int quantidade,
                          long precoUnitarioCentavos, long subtotalCentavos) {
        static ItemDto de(AtendimentoProcedimento i) {
            Procedimento p = i.getProcedimento();
            return new ItemDto(p.getId(), p.getCodigo(), p.getDescricao(), i.getQuantidade(),
                    i.getPrecoUnitarioCentavos(), i.subtotalCentavos());
        }
    }

    public record AtendimentoDto(int id, int animalId, String animal, int tutorId, int veterinarioId,
                                 String veterinario, String dataHora, String status, String observacoes,
                                 List<ItemDto> itens, long totalCentavos) {
        static AtendimentoDto de(Atendimento a, List<AtendimentoProcedimento> itens) {
            List<ItemDto> dtos = itens.stream().map(ItemDto::de).toList();
            long total = dtos.stream().mapToLong(ItemDto::subtotalCentavos).sum();
            return new AtendimentoDto(a.getId(), a.getAnimal().getId(), a.getAnimal().getNome(),
                    a.getAnimal().getTutor().getId(), a.getVeterinario().getId(), a.getVeterinario().getNome(),
                    a.getDataHora(), a.getStatus().name(), a.getObservacoes(), dtos, total);
        }
    }

    public record FaturaDto(int id, int atendimentoId, long valorCentavos, String vencimento, String status,
                            String emitidaEm, String pagaEm) {
        static FaturaDto de(Fatura f) {
            return new FaturaDto(f.getId(), f.getAtendimento().getId(), f.getValorCentavos(), f.getVencimento(),
                    f.getStatus().name(), f.getEmitidaEm(), f.getPagaEm());
        }
    }

    public record OutboxDto(long id, String eventId, String tipo, String criadoEm, String publicadoEm, String idStream) {
        static OutboxDto de(OutboxEvento o) {
            return new OutboxDto(o.getId(), o.getEventId(), o.getTipo(), o.getCriadoEm(), o.getPublicadoEm(), o.getIdStream());
        }
    }
}
