package br.ufg.inf.petcare.clinica.web;

import br.ufg.inf.petcare.clinica.servico.Excecoes.NaoEncontrado;
import br.ufg.inf.petcare.clinica.servico.Excecoes.RegraNegocio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.format.DateTimeParseException;
import java.util.Map;

/** Converte exceções em respostas HTTP com corpo {@code {"erro": "..."}}. */
@RestControllerAdvice
public class ApiErros {

    @ExceptionHandler(NaoEncontrado.class)
    public ResponseEntity<Map<String, String>> naoEncontrado(NaoEncontrado e) {
        return erro(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(RegraNegocio.class)
    public ResponseEntity<Map<String, String>> regra(RegraNegocio e) {
        return erro(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler({IllegalArgumentException.class, DateTimeParseException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<Map<String, String>> invalido(Exception e) {
        return erro(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    private static ResponseEntity<Map<String, String>> erro(HttpStatus status, String mensagem) {
        return ResponseEntity.status(status).body(Map.of("erro", mensagem == null ? status.getReasonPhrase() : mensagem));
    }
}
