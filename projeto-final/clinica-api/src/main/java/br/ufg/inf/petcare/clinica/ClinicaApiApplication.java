package br.ufg.inf.petcare.clinica;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Backend da unidade <b>Clínica Veterinária</b> (consultas, exames, cirurgias e faturamento).
 * Persistência relacional com ORMLite + SQLite; integração com o ERP+CRM por Redis Streams.
 */
@SpringBootApplication
@EnableScheduling
public class ClinicaApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClinicaApiApplication.class, args);
    }
}
