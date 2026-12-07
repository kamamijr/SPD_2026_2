package br.ufg.inf.petcare.clinica.persistencia;

import br.ufg.inf.petcare.clinica.model.Animal;
import br.ufg.inf.petcare.clinica.model.Atendimento;
import br.ufg.inf.petcare.clinica.model.AtendimentoProcedimento;
import br.ufg.inf.petcare.clinica.model.Fatura;
import br.ufg.inf.petcare.clinica.model.OutboxEvento;
import br.ufg.inf.petcare.clinica.model.Procedimento;
import br.ufg.inf.petcare.clinica.model.Tutor;
import br.ufg.inf.petcare.clinica.model.Veterinario;
import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.jdbc.JdbcPooledConnectionSource;
import com.j256.ormlite.misc.TransactionManager;
import com.j256.ormlite.table.TableUtils;

import java.sql.SQLException;
import java.util.concurrent.Callable;

/**
 * Banco relacional da Clínica (SQLite via ORMLite): cria as tabelas, expõe um DAO por entidade
 * e executa blocos em transação ({@link #emTransacao}).
 */
public class BancoClinica implements AutoCloseable {

    private final JdbcPooledConnectionSource fonte;

    public final Dao<Tutor, Integer> tutores;
    public final Dao<Animal, Integer> animais;
    public final Dao<Veterinario, Integer> veterinarios;
    public final Dao<Procedimento, Integer> procedimentos;
    public final Dao<Atendimento, Integer> atendimentos;
    public final Dao<AtendimentoProcedimento, Integer> itensAtendimento;
    public final Dao<Fatura, Integer> faturas;
    public final Dao<OutboxEvento, Long> outbox;

    /** @param arquivo caminho do arquivo SQLite (criado se não existir) */
    public BancoClinica(String arquivo) {
        try {
            fonte = new JdbcPooledConnectionSource("jdbc:sqlite:" + arquivo + "?busy_timeout=5000");
            tutores = criar(Tutor.class);
            animais = criar(Animal.class);
            veterinarios = criar(Veterinario.class);
            procedimentos = criar(Procedimento.class);
            atendimentos = criar(Atendimento.class);
            itensAtendimento = criar(AtendimentoProcedimento.class);
            faturas = criar(Fatura.class);
            outbox = criar(OutboxEvento.class);
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao abrir o banco da Clínica em " + arquivo, e);
        }
    }

    private <T, I> Dao<T, I> criar(Class<T> classe) throws SQLException {
        TableUtils.createTableIfNotExists(fonte, classe);
        return DaoManager.createDao(fonte, classe);
    }

    /**
     * Executa {@code trabalho} em uma transação: tudo é gravado junto ou nada é gravado.
     * Exceções de negócio lançadas dentro do bloco desfazem a transação e são repassadas intactas.
     */
    public <T> T emTransacao(Callable<T> trabalho) {
        try {
            return TransactionManager.callInTransaction(fonte, trabalho);
        } catch (SQLException e) {
            if (e.getCause() instanceof RuntimeException causa) {
                throw causa;
            }
            throw new IllegalStateException("Falha no banco da Clínica: " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        try {
            fonte.close();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao fechar o banco da Clínica", e);
        }
    }
}
