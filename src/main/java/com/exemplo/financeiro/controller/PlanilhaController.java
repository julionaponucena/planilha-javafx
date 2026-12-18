package com.exemplo.financeiro.controller;

import com.exemplo.financeiro.cell.AcaoCell;
import com.exemplo.financeiro.cell.DataCell;
import com.exemplo.financeiro.cell.DescricaoCell;
import com.exemplo.financeiro.cell.ValorCell;
import com.exemplo.financeiro.formaters.ConversorValor;
import com.exemplo.financeiro.formaters.FormatadorData;
import com.exemplo.financeiro.formaters.FormatadorMoeda;
import com.exemplo.financeiro.viewmodel.PlanilhaViewModel;
import com.exemplo.financeiro.viewmodel.vo.LancamentoVO;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Controller da planilha única. Só conhece {@link PlanilhaViewModel}:
 * recebe o ViewModel via construtor, injetado pelo
 * FXMLLoader.setControllerFactory. Carrega os lançamentos em
 * {@code initialize()} via {@code viewModel.carregar()}.
 */
public class PlanilhaController {

    private final FormatadorMoeda formatadorMoeda = new FormatadorMoeda();
    private final FormatadorData formatadorData = new FormatadorData();
    private final ConversorValor conversorValor = new ConversorValor();

    private final PlanilhaViewModel viewModel;

    // Primeiro caractere digitado com a célula selecionada (tipo-para-editar),
    // consumido pela célula certa no startEdit.
    private final AtomicReference<String> digitacaoData = new AtomicReference<>();
    private final AtomicReference<String> digitacaoDescricao = new AtomicReference<>();
    private final AtomicReference<String> digitacaoValor = new AtomicReference<>();
    // O KEY_TYPED do mesmo toque que abriu a edição chegaria ao editor novo
    // e duplicaria o caractere; o primeiro typed após tipo-para-editar é suprimido.
    private boolean suprimirProximoTyped;

    @FXML private TableView<LancamentoVO> tabela;
    @FXML private TableColumn<LancamentoVO, LocalDate> colunaData;
    @FXML private TableColumn<LancamentoVO, String> colunaDescricao;
    @FXML private TableColumn<LancamentoVO, BigDecimal> colunaValor;
    @FXML private TableColumn<LancamentoVO, Void> colunaAcoes;
    @FXML private Label rotuloEntradas;
    @FXML private Label rotuloSaidas;
    @FXML private Label rotuloSaldoFinal;

    public PlanilhaController(PlanilhaViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @FXML
    private void initialize() {
        tabela.setEditable(true);
        tabela.setItems(viewModel.getLinhas());
        viewModel.carregar();
        tabela.setPlaceholder(new Label("Planilha vazia. Clique em + Nova linha."));
        tabela.addEventFilter(KeyEvent.KEY_TYPED, evento -> {
            if (suprimirProximoTyped) {
                suprimirProximoTyped = false;
                evento.consume();
            }
        });
        tabela.setOnKeyPressed(evento -> {
            if (evento.getCode() == KeyCode.DELETE && tabela.getEditingCell() == null) {
                removerLinha();
                return;
            }
            aoDigitarComCelulaSelecionada(evento);
        });

        colunaData.setCellValueFactory(cell -> cell.getValue().data());
        colunaDescricao.setCellValueFactory(cell -> cell.getValue().descricao());
        colunaValor.setCellValueFactory(cell -> cell.getValue().valor());

        colunaData.setCellFactory(coluna -> {
            DataCell celula = new DataCell(formatadorData, digitacaoData);
            celula.setNavegacao(this::moverAposConfirmar);
            return celula;
        });
        colunaDescricao.setCellFactory(coluna -> {
            DescricaoCell celula = new DescricaoCell(digitacaoDescricao);
            celula.setNavegacao(this::moverAposConfirmar);
            return celula;
        });
        colunaValor.setCellFactory(coluna -> {
            ValorCell celula = new ValorCell(conversorValor, formatadorMoeda, digitacaoValor);
            celula.setNavegacao(this::moverAposConfirmar);
            return celula;
        });

        colunaAcoes.setCellFactory(coluna -> new AcaoCell(this::confirmarExclusao));

        rotuloEntradas.textProperty().bind(viewModel.getTotais().totalEntradasTexto());
        rotuloSaidas.textProperty().bind(viewModel.getTotais().totalSaidasTexto());
        rotuloSaldoFinal.textProperty().bind(viewModel.getTotais().saldoFinalTexto());
        viewModel.getTotais().saldoNegativo().addListener((obs, antigo, novo) ->
                atualizarCorSaldo(novo));
        atualizarCorSaldo(viewModel.getTotais().isSaldoNegativo());
    }

    /**
     * Tipo-para-editar: digitar com a célula selecionada já abre o editor
     * daquele caractere (dígito na data/valor, sinal no valor, texto na descrição).
     */
    private void aoDigitarComCelulaSelecionada(KeyEvent evento) {
        if (tabela.getEditingCell() != null || evento.isControlDown()
                || evento.isAltDown() || evento.isMetaDown()) {
            return;
        }
        String texto = caractereDoCodigo(evento);
        if (texto == null || texto.length() != 1 || Character.isISOControl(texto.charAt(0))) {
            return;
        }
        TablePosition<?, ?> posicao = posicaoAtual();
        if (posicao == null || posicao.getRow() < 0
                || posicao.getRow() >= tabela.getItems().size()) {
            return;
        }
        char c = texto.charAt(0);
        AtomicReference<String> destino;
        switch (posicao.getColumn()) {
            case 0 -> {
                if (!Character.isDigit(c)) {
                    return;
                }
                destino = digitacaoData;
            }
            case 1 -> destino = digitacaoDescricao;
            case 2 -> {
                if (!(Character.isDigit(c) || c == '+' || c == '-' || c == ',' || c == '.')) {
                    return;
                }
                destino = digitacaoValor;
            }
            default -> {
                return;
            }
        }
        destino.set(c == '.' && posicao.getColumn() == 2 ? "," : texto);
        suprimirProximoTyped = true;
        tabela.edit(posicao.getRow(), tabela.getColumns().get(posicao.getColumn()));
        evento.consume();
    }

    /**
     * Em KEY_PRESSED, {@code getCharacter()} é sempre undefined e
     * {@code getText()} é o nome da tecla. Dígitos e sinais são derivados
     * do KeyCode (independe de layout); demais teclas usam o texto.
     */
    private String caractereDoCodigo(KeyEvent evento) {
        KeyCode codigo = evento.getCode();
        if (codigo.isDigitKey()) {
            String nome = codigo.getName();
            return nome.substring(nome.length() - 1);
        }
        return switch (codigo) {
            case SUBTRACT, MINUS -> "-";
            case ADD -> "+";
            case EQUALS -> evento.isShiftDown() ? "+" : "=";
            case COMMA -> ",";
            case PERIOD, DECIMAL -> ".";
            default -> {
                String texto = evento.getText();
                yield texto != null && texto.length() == 1
                        && !Character.isISOControl(texto.charAt(0)) ? texto : "";
            }
        };
    }

    private TablePosition<?, ?> posicaoAtual() {
        TablePosition<?, ?> focada = tabela.getFocusModel().getFocusedCell();
        if (focada != null && focada.getRow() >= 0 && focada.getColumn() >= 0) {
            return focada;
        }
        return tabela.getSelectionModel().getSelectedCells().stream()
                .findFirst().orElse(null);
    }

    /**
     * Tab/Enter após confirmar: Enter desce na mesma coluna, Tab anda entre
     * Data → Descrição → Valor (virando a linha). Sair do Valor da última
     * linha cria uma nova linha já em edição na Data.
     */
    private void moverAposConfirmar(TableCell<?, ?> celula, int deltaLinha, int deltaColuna) {
        int linha = celula.getIndex();
        int coluna = tabela.getColumns().indexOf(celula.getTableColumn());
        int total = tabela.getItems().size();
        if (linha < 0 || coluna < 0 || total == 0) {
            return;
        }
        int novaLinha = linha + deltaLinha;
        int novaColuna = coluna + deltaColuna;
        if (deltaColuna != 0) {
            while (novaColuna > 2) {
                novaColuna = 0;
                novaLinha++;
            }
            while (novaColuna < 0) {
                novaColuna = 2;
                novaLinha--;
            }
        }
        if (novaLinha >= total) {
            if (coluna == 2) {
                adicionarLinha();
                return;
            }
            novaLinha = total - 1;
        }
        if (novaLinha < 0) {
            novaLinha = 0;
        }
        TableColumn<LancamentoVO, ?> colunaDestino = tabela.getColumns().get(novaColuna);
        tabela.getSelectionModel().select(novaLinha);
        tabela.getFocusModel().focus(novaLinha, colunaDestino);
        tabela.scrollTo(novaLinha);
        tabela.scrollToColumn(colunaDestino);
        tabela.edit(novaLinha, colunaDestino);
    }

    private void atualizarCorSaldo(boolean saldoNegativo) {
        if (saldoNegativo) {
            rotuloSaldoFinal.getStyleClass().add("saldo-negativo");
        } else {
            rotuloSaldoFinal.getStyleClass().remove("saldo-negativo");
        }
    }

    @FXML
    private void adicionarLinha() {
        LancamentoVO nova = viewModel.adicionarLinha();
        int indice = viewModel.getLinhas().indexOf(nova);
        tabela.getSelectionModel().select(nova);
        tabela.scrollTo(indice);
        tabela.scrollToColumn(colunaData);
        // Célula da linha nova pode ainda não existir neste pulse; editar no próximo.
        Platform.runLater(() -> {
            if (tabela.getEditingCell() == null) {
                tabela.getFocusModel().focus(indice, colunaData);
                tabela.edit(indice, colunaData);
            }
        });
    }

    private void removerLinha() {
        LancamentoVO selecionada = tabela.getSelectionModel().getSelectedItem();
        if (selecionada != null) {
            confirmarExclusao(selecionada);
        }
    }

    private void confirmarExclusao(LancamentoVO selecionada) {
        if (selecionada == null) {
            return;
        }

        Alert dialogo = new Alert(Alert.AlertType.CONFIRMATION);
        dialogo.setTitle("Excluir linha");
        dialogo.setHeaderText("Excluir este lançamento?");
        String data = selecionada.getData() == null
                ? "(sem data)" : formatadorData.formatar(selecionada.getData());
        dialogo.setContentText(data
                + " | " + (selecionada.getDescricao().isBlank()
                        ? "(sem descrição)" : selecionada.getDescricao())
                + " | " + formatadorMoeda.formatar(selecionada.getValor()) + "\n\nEsta ação não pode ser desfeita.");
        ButtonType excluir = new ButtonType("Excluir");
        dialogo.getButtonTypes().setAll(excluir, ButtonType.CANCEL);
        dialogo.setOnShown(evento -> {
            Button cancelar = (Button) dialogo.getDialogPane().lookupButton(ButtonType.CANCEL);
            Button botaoExcluirDialogo = (Button) dialogo.getDialogPane().lookupButton(excluir);
            if (cancelar != null) {
                cancelar.setDefaultButton(true);
            }
            if (botaoExcluirDialogo != null) {
                botaoExcluirDialogo.setDefaultButton(false);
            }
        });
        dialogo.showAndWait().ifPresent(resposta -> {
            if (resposta == excluir) {
                viewModel.remover(selecionada);
            }
        });
    }
}
