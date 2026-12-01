package br.ufg.inf.petcare.erp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

/**
 * <b>ERP+CRM unificado</b> do grupo PetCare: usado pelo administrativo depois da aquisição da
 * Clínica e da LifeCare. Não substitui os sistemas das unidades; recebe os eventos delas,
 * unifica as pessoas (cliente 360), consolida o contas a receber e decide o crédito do grupo.
 */
@SpringBootApplication
@EnableMongoRepositories(considerNestedRepositories = true)
public class ErpCrmApplication {

    public static void main(String[] args) {
        SpringApplication.run(ErpCrmApplication.class, args);
    }
}
