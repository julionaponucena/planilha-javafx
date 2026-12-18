package com.exemplo.financeiro.cell;

import com.exemplo.financeiro.formaters.FormatadorData;
import com.exemplo.financeiro.viewmodel.vo.LancamentoVO;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class DataCellTest {

    private static boolean toolkitDisponivel;

    @BeforeAll
    static void iniciarToolkit() {
        try {
            CountDownLatch pronto = new CountDownLatch(1);
            Platform.startup(pronto::countDown);
            toolkitDisponivel = pronto.await(10, TimeUnit.SECONDS);
            if (toolkitDisponivel) {
                Platform.setImplicitExit(false);
            }
        } catch (Throwable erro) {
            toolkitDisponivel = false;
        }
    }

    @AfterAll
    static void encerrarToolkit() {
        if (toolkitDisponivel) {
            Platform.exit();
        }
    }

    @Test
    void reabreEdicaoComDataOriginalAposCancelar() {
        assumeTrue(toolkitDisponivel, "Toolkit JavaFX indisponível");
        executarFx(() -> {
            Cenario cenario = criarCenario();
            try {
                cenario.tabela().edit(0, cenario.coluna());
                DataCell celula = localizarCelula(cenario.tabela(), 0);
                assertTrue(celula.isEditing());
                TextField campo = campo(celula);
                assertEquals("01/01/2026", campo.getText());

                campo.selectAll();
                digitar(campo, "31022026");
                fireKey(campo, KeyCode.ENTER, false);
                assertTrue(celula.isEditing(), "data inexistente permanece em edição");
                assertTrue(campo.getStyleClass().contains("data-invalida"));

                fireKey(campo, KeyCode.ESCAPE, false);
                assertFalse(celula.isEditing());
                assertEquals("01/01/2026", celula.getText());

                cenario.tabela().edit(0, cenario.coluna());
                assertTrue(celula.isEditing());
                campo = campo(celula);
                assertEquals("01/01/2026", campo.getText());
                assertFalse(campo.getStyleClass().contains("data-invalida"));
            } finally {
                cenario.stage().close();
            }
            return null;
        });
    }

    @Test
    void tipoParaEditarEAbrirNovamenteMantemEdicaoAtiva() {
        assumeTrue(toolkitDisponivel, "Toolkit JavaFX indisponível");
        executarFx(() -> {
            Cenario cenario = criarCenario();
            try {
                cenario.digitacao().set("01012026");
                cenario.tabela().edit(0, cenario.coluna());
                DataCell celula = localizarCelula(cenario.tabela(), 0);
                assertTrue(celula.isEditing());
                TextField campo = campo(celula);
                assertEquals("01/01/2026", campo.getText());

                fireKey(campo, KeyCode.ENTER, false);
                assertFalse(celula.isEditing());
                assertEquals(LocalDate.of(2026, 1, 1), cenario.linhas().get(0).getData());

                cenario.tabela().edit(0, cenario.coluna());
                assertTrue(celula.isEditing(), "abrir de novo após tipo-para-editar deve continuar editando");
                campo = campo(celula);
                assertEquals("01/01/2026", campo.getText());
            } finally {
                cenario.stage().close();
            }
            return null;
        });
    }

    @Test
    void cliqueSimplesNoCampoPosicionaCaretSemSubstituirTudo() {
        assumeTrue(toolkitDisponivel, "Toolkit JavaFX indisponível");
        executarFx(() -> {
            Cenario cenario = criarCenario();
            try {
                cenario.tabela().edit(0, cenario.coluna());
                DataCell celula = localizarCelula(cenario.tabela(), 0);
                TextField campo = campo(celula);

                fireMousePressed(campo, 1);
                campo.selectRange(campo.getText().length(), campo.getText().length());
                fireKey(campo, KeyCode.BACK_SPACE, false);

                assertEquals("01/01/202", campo.getText());
            } finally {
                cenario.stage().close();
            }
            return null;
        });
    }

    @Test
    void digitarNoFimDaDataNaoApagaTexto() {
        assumeTrue(toolkitDisponivel, "Toolkit JavaFX indisponível");
        executarFx(() -> {
            Cenario cenario = criarCenario();
            try {
                cenario.tabela().edit(0, cenario.coluna());
                DataCell celula = localizarCelula(cenario.tabela(), 0);
                TextField campo = campo(celula);

                fireMousePressed(campo, 1);
                assertEquals(10, campo.getSelection().getStart());
                assertEquals(10, campo.getSelection().getEnd());
                digitar(campo, "01022026");

                assertEquals("01/01/2026", campo.getText());
                fireKey(campo, KeyCode.ENTER, false);
                assertFalse(celula.isEditing());
                assertEquals(LocalDate.of(2026, 1, 1), cenario.linhas().get(0).getData());
            } finally {
                cenario.stage().close();
            }
            return null;
        });
    }

    @Test
    void cliqueDuploMantemTextoDaData() {
        assumeTrue(toolkitDisponivel, "Toolkit JavaFX indisponível");
        executarFx(() -> {
            Cenario cenario = criarCenario();
            try {
                cenario.tabela().edit(0, cenario.coluna());
                DataCell celula = localizarCelula(cenario.tabela(), 0);
                TextField campo = campo(celula);

                fireMousePressed(campo, 2);
                campo.selectRange(campo.getText().length(), campo.getText().length());
                digitar(campo, "02032026");

                assertEquals("01/01/2026", campo.getText());
            } finally {
                cenario.stage().close();
            }
            return null;
        });
    }

    @Test
    void digitarNoMeioDaDataSobrescreveDigito() {
        assumeTrue(toolkitDisponivel, "Toolkit JavaFX indisponível");
        executarFx(() -> {
            Cenario cenario = criarCenario();
            try {
                cenario.tabela().edit(0, cenario.coluna());
                DataCell celula = localizarCelula(cenario.tabela(), 0);
                TextField campo = campo(celula);

                campo.selectRange(1, 1);
                digitar(campo, "5");

                assertEquals("05/01/2026", campo.getText());
                fireKey(campo, KeyCode.ENTER, false);
                assertEquals(LocalDate.of(2026, 1, 5), cenario.linhas().get(0).getData());
            } finally {
                cenario.stage().close();
            }
            return null;
        });
    }

    @Test
    void abrirEdicaoColocaCaretNoFimSemSelecionarData() {
        assumeTrue(toolkitDisponivel, "Toolkit JavaFX indisponível");
        AtomicReference<Cenario> criado = new AtomicReference<>();
        executarFx(() -> {
            Cenario cenario = criarCenario();
            criado.set(cenario);
            cenario.tabela().edit(0, cenario.coluna());
            return null;
        });
        executarFx(() -> {
            Cenario cenario = criado.get();
            try {
                DataCell celula = localizarCelula(cenario.tabela(), 0);
                TextField campo = campo(celula);
                assertTrue(celula.isEditing());
                assertEquals("01/01/2026", campo.getText());
                assertEquals(10, campo.getSelection().getStart());
                assertEquals(10, campo.getSelection().getEnd());
                assertEquals(campo, cenario.stage().getScene().getFocusOwner());
            } finally {
                cenario.stage().close();
            }
            return null;
        });
    }

    @Test
    void dataVaziaAbreEditorEmBrancoEAceitaDigitacao() {
        assumeTrue(toolkitDisponivel, "Toolkit JavaFX indisponível");
        executarFx(() -> {
            Cenario cenario = criarCenario();
            try {
                cenario.linhas().get(0).setData(null);
                cenario.tabela().refresh();
                aplicarCss(cenario);
                cenario.tabela().edit(0, cenario.coluna());
                DataCell celula = localizarCelula(cenario.tabela(), 0);
                TextField campo = campo(celula);

                assertEquals("", campo.getText());
                digitar(campo, "15102026");
                assertEquals("15/10/2026", campo.getText());
                fireKey(campo, KeyCode.ENTER, false);

                assertFalse(celula.isEditing());
                assertEquals(LocalDate.of(2026, 10, 15), cenario.linhas().get(0).getData());
            } finally {
                cenario.stage().close();
            }
            return null;
        });
    }

    @Test
    void cliqueUnicoAbreEdicaoEmLinhaNaoSelecionada() {
        assumeTrue(toolkitDisponivel, "Toolkit JavaFX indisponível");
        executarFx(() -> {
            Cenario cenario = criarCenario();
            try {
                cenario.tabela().getSelectionModel().select(1);
                cenario.tabela().getFocusModel().focus(1, cenario.coluna());
                DataCell celula = localizarCelula(cenario.tabela(), 1);
                assertFalse(celula.isEditing());

                Event.fireEvent(celula, new MouseEvent(
                        MouseEvent.MOUSE_CLICKED, 5, 5, 5, 5, MouseButton.PRIMARY, 1,
                        false, false, false, false, true, false, false, false, false, false, null));

                assertTrue(celula.isEditing(), "clique único deve abrir o editor");
                assertNotNull(celula.getGraphic());
                TextField campo = campo(celula);
                assertEquals("02/02/2026", campo.getText());
                assertEquals(campo, cenario.stage().getScene().getFocusOwner());
            } finally {
                cenario.stage().close();
            }
            return null;
        });
    }

    @Test
    void selecionarDataNoCalendarioConfirmaEdicao() {
        assumeTrue(toolkitDisponivel, "Toolkit JavaFX indisponível");
        executarFx(() -> {
            Cenario cenario = criarCenario();
            try {
                cenario.tabela().edit(0, cenario.coluna());
                DataCell celula = localizarCelula(cenario.tabela(), 0);
                aplicarCss(cenario);
                Button botao = (Button) celula.getGraphic().lookup(".botao-calendario");
                DatePicker calendario = (DatePicker) celula.getGraphic().lookup(".date-picker");
                assertNotNull(botao);
                assertNotNull(calendario);

                botao.fire();
                assertTrue(calendario.isShowing());
                calendario.setValue(LocalDate.of(2026, 3, 15));

                assertFalse(celula.isEditing());
                assertEquals(LocalDate.of(2026, 3, 15), cenario.linhas().get(0).getData());
            } finally {
                cenario.stage().close();
            }
            return null;
        });
    }

    private record Cenario(Stage stage, TableView<LancamentoVO> tabela,
                           TableColumn<LancamentoVO, LocalDate> coluna,
                           javafx.collections.ObservableList<LancamentoVO> linhas,
                           AtomicReference<String> digitacao, LocalDate dataInicial) {
    }

    private Cenario criarCenario() {
        LocalDate dataInicial = LocalDate.of(2026, 1, 1);
        LancamentoVO primeira = new LancamentoVO(null, null, null);
        primeira.setData(dataInicial);
        LancamentoVO segunda = new LancamentoVO(null, null, null);
        segunda.setData(LocalDate.of(2026, 2, 2));

        var linhas = FXCollections.observableArrayList(primeira, segunda);
        AtomicReference<String> digitacao = new AtomicReference<>();
        TableColumn<LancamentoVO, LocalDate> coluna = new TableColumn<>("Data");
        coluna.setCellValueFactory(celula -> celula.getValue().data());
        coluna.setCellFactory(c -> new DataCell(new FormatadorData(), digitacao));

        TableView<LancamentoVO> tabela = new TableView<>(linhas);
        tabela.setEditable(true);
        tabela.getColumns().add(coluna);

        Stage stage = new Stage();
        stage.setScene(new Scene(new StackPane(tabela), 400, 300));
        stage.show();
        aplicarCss(new Cenario(stage, tabela, coluna, linhas, digitacao, dataInicial));
        return new Cenario(stage, tabela, coluna, linhas, digitacao, dataInicial);
    }

    private static void aplicarCss(Cenario cenario) {
        cenario.tabela().applyCss();
        cenario.tabela().layout();
    }

    private static DataCell localizarCelula(TableView<LancamentoVO> tabela, int linha) {
        return tabela.lookupAll(".table-cell").stream()
                .filter(DataCell.class::isInstance)
                .map(DataCell.class::cast)
                .filter(celula -> celula.getIndex() == linha && celula.getTableColumn() != null)
                .findFirst()
                .orElseThrow();
    }

    private static TextField campo(DataCell celula) {
        return (TextField) celula.getGraphic().lookup(".text-field");
    }

    private static void fireKey(TextField campo, KeyCode codigo, boolean shift) {
        Event.fireEvent(campo, new KeyEvent(
                KeyEvent.KEY_PRESSED, "", "", codigo, shift, false, false, false));
    }

    private static void fireMousePressed(TextField campo, int cliques) {
        Event.fireEvent(campo, new MouseEvent(
                MouseEvent.MOUSE_PRESSED, 5, 5, 5, 5, MouseButton.PRIMARY, cliques,
                false, false, false, false, true, false, false, false, false, false, null));
    }

    private static void digitar(TextField campo, String digitos) {
        for (char digito : digitos.toCharArray()) {
            KeyCode codigo = KeyCode.valueOf("DIGIT" + digito);
            Event.fireEvent(campo, new KeyEvent(
                    KeyEvent.KEY_PRESSED, "", "", codigo, false, false, false, false));
            Event.fireEvent(campo, new KeyEvent(
                    KeyEvent.KEY_TYPED, String.valueOf(digito), "",
                    KeyCode.UNDEFINED, false, false, false, false));
            Event.fireEvent(campo, new KeyEvent(
                    KeyEvent.KEY_RELEASED, "", "", codigo, false, false, false, false));
        }
    }

    private static <T> T executarFx(Callable<T> acao) {
        try {
            FutureTask<T> tarefa = new FutureTask<>(acao);
            Platform.runLater(tarefa);
            return tarefa.get(15, TimeUnit.SECONDS);
        } catch (Exception erro) {
            throw new AssertionError("Falha no thread JavaFX", erro);
        }
    }
}
