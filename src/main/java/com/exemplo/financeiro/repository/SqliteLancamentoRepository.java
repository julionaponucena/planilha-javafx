package com.exemplo.financeiro.repository;

import com.exemplo.financeiro.model.Lancamento;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Persistência em SQLite. O schema é criado pelas migrations do Flyway
 * ({@link MigracaoBanco}); este repositório apenas lê e grava linhas,
 * na ordem de inserção. O valor é guardado como texto para preservar
 * a escala exata do {@link BigDecimal}, sem erro de ponto flutuante.
 */
public class SqliteLancamentoRepository implements LancamentoRepository {

    private final Path banco;

    public SqliteLancamentoRepository(Path banco) {
        this.banco = Objects.requireNonNull(banco, "banco");
    }

    private Connection abrirConexao() throws SQLException {
        Path diretorio = banco.toAbsolutePath().getParent();
        try {
            if (diretorio != null) {
                Files.createDirectories(diretorio);
            }
        } catch (IOException e) {
            throw new SQLException(e);
        }
        return DriverManager.getConnection("jdbc:sqlite:" + banco.toAbsolutePath());
    }

    @Override
    public List<Lancamento> carregarTodos() {
        List<Lancamento> lancamentos = new ArrayList<>();
        String sql = "SELECT data, descricao, valor FROM lancamento ORDER BY id ASC";
        try (Connection conexao = abrirConexao();
             Statement comando = conexao.createStatement();
             ResultSet resultado = comando.executeQuery(sql)) {
            while (resultado.next()) {
                String dataTexto = resultado.getString("data");
                LocalDate data = dataTexto == null || dataTexto.isBlank()
                        ? null : LocalDate.parse(dataTexto);
                lancamentos.add(new Lancamento(
                        data,
                        resultado.getString("descricao"),
                        new BigDecimal(resultado.getString("valor"))
                                .setScale(2, RoundingMode.HALF_UP)
                ));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Não foi possível carregar a planilha.", e);
        }
        return lancamentos;
    }

    @Override
    public void salvarTodos(List<Lancamento> lancamentos) {
        String apagar = "DELETE FROM lancamento";
        String inserir = "INSERT INTO lancamento (data, descricao, valor) VALUES (?, ?, ?)";
        try (Connection conexao = abrirConexao()) {
            boolean autocommitOriginal = conexao.getAutoCommit();
            try {
                conexao.setAutoCommit(false);
                try (Statement comando = conexao.createStatement()) {
                    comando.execute(apagar);
                }
                try (PreparedStatement insercao = conexao.prepareStatement(inserir)) {
                    for (Lancamento linha : lancamentos) {
                        BigDecimal valor = linha.getValor() == null ? BigDecimal.ZERO : linha.getValor();
                        insercao.setString(1, linha.getData() == null ? null : linha.getData().toString());
                        insercao.setString(2, linha.getDescricao() == null ? "" : linha.getDescricao());
                        insercao.setString(3, valor.setScale(2, RoundingMode.HALF_UP).toPlainString());
                        insercao.addBatch();
                    }
                    insercao.executeBatch();
                }
                conexao.commit();
            } catch (SQLException e) {
                try {
                    conexao.rollback();
                } catch (SQLException ignorada) {
                    // preserva a exceção original
                }
                throw e;
            } finally {
                conexao.setAutoCommit(autocommitOriginal);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Não foi possível salvar a planilha.", e);
        }
    }
}
