package br.ufg.inf.petcare.clinica.web;

import br.ufg.inf.petcare.clinica.servico.ClinicaServico;
import br.ufg.inf.petcare.clinica.web.Dtos.AnimalDto;
import br.ufg.inf.petcare.clinica.web.Dtos.AtualizaTutor;
import br.ufg.inf.petcare.clinica.web.Dtos.NovoAnimal;
import br.ufg.inf.petcare.clinica.web.Dtos.NovoTutor;
import br.ufg.inf.petcare.clinica.web.Dtos.TutorDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Tutores e seus animais ({@code /api/tutores}). */
@RestController
@RequestMapping("/api/tutores")
public class TutorController {

    private final ClinicaServico servico;

    public TutorController(ClinicaServico servico) {
        this.servico = servico;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TutorDto cadastrar(@RequestBody NovoTutor novo) {
        return TutorDto.de(servico.cadastrarTutor(novo.nome(), novo.cpf(), novo.telefone(), novo.email()));
    }

    @GetMapping
    public List<TutorDto> listar() {
        return servico.tutores().stream().map(TutorDto::de).toList();
    }

    @GetMapping("/{id}")
    public TutorDto buscar(@PathVariable int id) {
        return TutorDto.de(servico.tutor(id));
    }

    @PutMapping("/{id}")
    public TutorDto atualizar(@PathVariable int id, @RequestBody AtualizaTutor dados) {
        return TutorDto.de(servico.atualizarTutor(id, dados.nome(), dados.telefone(), dados.email()));
    }

    @PostMapping("/{id}/animais")
    @ResponseStatus(HttpStatus.CREATED)
    public AnimalDto cadastrarAnimal(@PathVariable int id, @RequestBody NovoAnimal novo) {
        return AnimalDto.de(servico.cadastrarAnimal(id, novo.nome(), novo.especie(), novo.raca(), novo.nascimento()));
    }

    @GetMapping("/{id}/animais")
    public List<AnimalDto> animais(@PathVariable int id) {
        return servico.animaisDoTutor(id).stream().map(AnimalDto::de).toList();
    }
}
