package com.exemplo.financeiro.repository;

import com.exemplo.financeiro.model.Lancamento;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SqliteLancamentoRepositoryTest {

    @TempDir
    Path diretorio;

    @Test
    void salvaECarregaDataNula() {
        Path banco = diretorio.resolve("planilha.db");
        new MigracaoBanco(banco).aplicar();
        SqliteLancamentoRepository repositorio = new SqliteLancamentoRepository(banco);
        LocalDate data = LocalDate.of(2026, 1, 15);

        repositorio.salvarTodos(List.of(
                new Lancamento(null, "", new BigDecimal("0.00")),
                new Lancamento(data, "Mercado", new BigDecimal("25.50"))));

        List<Lancamento> carregados = repositorio.carregarTodos();
        assertEquals(2, carregados.size());
        assertNull(carregados.get(0).getData());
        assertEquals("", carregados.get(0).getDescricao());
        assertEquals(new BigDecimal("0.00"), carregados.get(0).getValor());
        assertEquals(data, carregados.get(1).getData());
        assertEquals("Mercado", carregados.get(1).getDescricao());
        assertEquals(new BigDecimal("25.50"), carregados.get(1).getValor());
    }

    @Test
    void migracaoDaDataNulaPreservaRegistrosExistentes() throws Exception {
        Path banco = diretorio.resolve("existente.db");
        Flyway.configure()
                .dataSource("jdbc:sqlite:" + banco.toAbsolutePath(), "", "")
                .locations("classpath:db/migration")
                .target("1")
                .load()
                .migrate();
        LocalDate data = LocalDate.of(2026, 2, 3);
        try (Connection conexao = DriverManager.getConnection(
                "jdbc:sqlite:" + banco.toAbsolutePath());
             PreparedStatement insercao = conexao.prepareStatement(
                     "INSERT INTO lancamento (data, descricao, valor) VALUES (?, ?, ?)")) {
            insercao.setString(1, data.toString());
            insercao.setString(2, "Salário");
            insercao.setString(3, "1000.00");
            insercao.executeUpdate();
        }

        new MigracaoBanco(banco).aplicar();

        List<Lancamento> carregados = new SqliteLancamentoRepository(banco).carregarTodos();
        assertEquals(1, carregados.size());
        assertEquals(data, carregados.get(0).getData());
        assertEquals("Salário", carregados.get(0).getDescricao());
        assertEquals(new BigDecimal("1000.00"), carregados.get(0).getValor());
    }
}
