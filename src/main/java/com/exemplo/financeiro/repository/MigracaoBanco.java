package com.exemplo.financeiro.repository;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Aplica as migrations versionadas do Flyway no banco SQLite.
 * Deve ser executado na startup, antes de qualquer uso do
 * {@link SqliteLancamentoRepository}.
 */
public class MigracaoBanco {

    private final Path banco;

    public MigracaoBanco(Path banco) {
        this.banco = Objects.requireNonNull(banco, "banco");
    }

    public void aplicar() {
        try {
            Flyway.configure()
                    .dataSource("jdbc:sqlite:" + banco.toAbsolutePath(), "", "")
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();
        } catch (FlywayException e) {
            throw new IllegalStateException("Não foi possível aplicar as migrações do banco de dados.", e);
        }
    }
}
