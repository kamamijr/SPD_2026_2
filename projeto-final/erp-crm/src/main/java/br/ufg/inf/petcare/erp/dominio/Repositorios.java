package br.ufg.inf.petcare.erp.dominio;

import br.ufg.inf.petcare.erp.dominio.Tipos.Origem;
import br.ufg.inf.petcare.erp.dominio.Tipos.StatusTitulo;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/** Repositórios Spring Data MongoDB (ODM); as consultas são derivadas do nome do método. */
public final class Repositorios {

    private Repositorios() {
    }

    public interface PessoaRepository extends MongoRepository<Pessoa, String> {
        Optional<Pessoa> findByCpf(String cpf);

        Optional<Pessoa> findByVinculosTutorIdClinica(Integer tutorId);

        Optional<Pessoa> findByVinculosClienteIdLifecare(String clienteId);

        /** Clientes só da Clínica (oportunidade de venda na LifeCare). */
        List<Pessoa> findByVinculosClienteIdLifecareIsNull();

        /** Clientes só da LifeCare (oportunidade de atendimento na Clínica). */
        List<Pessoa> findByVinculosTutorIdClinicaIsNull();
    }

    public interface TituloRepository extends MongoRepository<Titulo, String> {
        Optional<Titulo> findByOrigemAndDocumento(Origem origem, String documento);

        List<Titulo> findByPessoaIdOrderByEmitidoEmAsc(String pessoaId);

        List<Titulo> findByPessoaIdAndStatus(String pessoaId, StatusTitulo status);

        List<Titulo> findByStatusOrderByVencimentoAsc(StatusTitulo status);
    }

    public interface InteracaoRepository extends MongoRepository<Interacao, String> {
        List<Interacao> findByPessoaIdOrderByQuandoAsc(String pessoaId);
    }

    public interface EventoProcessadoRepository extends MongoRepository<EventoProcessado, String> {
    }
}
