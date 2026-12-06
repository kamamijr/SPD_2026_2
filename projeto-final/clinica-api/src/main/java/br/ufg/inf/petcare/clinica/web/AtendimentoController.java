package br.ufg.inf.petcare.clinica.web;

import br.ufg.inf.petcare.clinica.model.Enums.StatusFatura;
import br.ufg.inf.petcare.clinica.model.Enums.TipoProcedimento;
import br.ufg.inf.petcare.clinica.servico.ClinicaServico;
import br.ufg.inf.petcare.clinica.web.Dtos.AtendimentoDto;
import br.ufg.inf.petcare.clinica.web.Dtos.FaturaDto;
import br.ufg.inf.petcare.clinica.web.Dtos.NovaFatura;
import br.ufg.inf.petcare.clinica.web.Dtos.NovoAtendimento;
import br.ufg.inf.petcare.clinica.web.Dtos.NovoProcedimento;
import br.ufg.inf.petcare.clinica.web.Dtos.NovoVeterinario;
import br.ufg.inf.petcare.clinica.web.Dtos.OutboxDto;
import br.ufg.inf.petcare.clinica.web.Dtos.ProcedimentoDto;
import br.ufg.inf.petcare.clinica.web.Dtos.VeterinarioDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Catálogo, atendimentos, faturas e observação do outbox ({@code /api/...}). */
@RestController
@RequestMapping("/api")
public class AtendimentoController {

    private final ClinicaServico servico;

    public AtendimentoController(ClinicaServico servico) {
        this.servico = servico;
    }

    @PostMapping("/veterinarios")
    @ResponseStatus(HttpStatus.CREATED)
    public VeterinarioDto cadastrarVeterinario(@RequestBody NovoVeterinario novo) {
        return VeterinarioDto.de(servico.cadastrarVeterinario(novo.nome(), novo.crmv()));
    }

    @GetMapping("/veterinarios")
    public List<VeterinarioDto> veterinarios() {
        return servico.veterinarios().stream().map(VeterinarioDto::de).toList();
    }

    @PostMapping("/procedimentos")
    @ResponseStatus(HttpStatus.CREATED)
    public ProcedimentoDto cadastrarProcedimento(@RequestBody NovoProcedimento novo) {
        TipoProcedimento tipo = novo.tipo() == null ? null : TipoProcedimento.valueOf(novo.tipo());
        return ProcedimentoDto.de(servico.cadastrarProcedimento(novo.codigo(), novo.descricao(), tipo, novo.precoCentavos()));
    }

    @GetMapping("/procedimentos")
    public List<ProcedimentoDto> procedimentos() {
        return servico.procedimentos().stream().map(ProcedimentoDto::de).toList();
    }

    @PostMapping("/atendimentos")
    @ResponseStatus(HttpStatus.CREATED)
    public AtendimentoDto registrarAtendimento(@RequestBody NovoAtendimento novo) {
        var atendimento = servico.registrarAtendimento(novo.animalId(), novo.veterinarioId(), novo.observacoes(), novo.itens());
        return AtendimentoDto.de(atendimento, servico.itensDoAtendimento(atendimento.getId()));
    }

    @GetMapping("/atendimentos/{id}")
    public AtendimentoDto atendimento(@PathVariable int id) {
        return AtendimentoDto.de(servico.atendimento(id), servico.itensDoAtendimento(id));
    }

    @PostMapping("/atendimentos/{id}/fatura")
    @ResponseStatus(HttpStatus.CREATED)
    public FaturaDto faturar(@PathVariable int id, @RequestBody(required = false) NovaFatura pedido) {
        int dias = pedido == null || pedido.diasVencimento() == null ? 30 : pedido.diasVencimento();
        return FaturaDto.de(servico.faturar(id, dias));
    }

    @GetMapping("/faturas")
    public List<FaturaDto> faturas(@RequestParam(required = false) StatusFatura status) {
        return servico.faturas(status).stream().map(FaturaDto::de).toList();
    }

    @PostMapping("/faturas/{id}/pagamento")
    public FaturaDto pagar(@PathVariable int id) {
        return FaturaDto.de(servico.pagarFatura(id));
    }

    /** Últimos eventos do outbox (pendentes e publicados), para acompanhar a integração. */
    @GetMapping("/outbox")
    public List<OutboxDto> outbox(@RequestParam(defaultValue = "20") int limite) {
        return servico.outboxRecentes(limite).stream().map(OutboxDto::de).toList();
    }
}
