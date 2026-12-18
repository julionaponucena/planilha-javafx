package com.exemplo.financeiro.cell;

import com.exemplo.financeiro.formaters.FormatadorData;
import com.exemplo.financeiro.viewmodel.vo.LancamentoVO;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableCell;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.time.LocalDate;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/** Célula editável de data: TextField com máscara dd/mm/aaaa e calendário opcional. */
public class DataCell extends TableCell<LancamentoVO, LocalDate> {

    private final TextField editor = new TextField();
    private final DatePicker calendario = new DatePicker();
    private final Button botaoCalendario = new Button("▾");
    private final HBox container;
    private final FormatadorData formatador;
    private final AtomicReference<String> digitacaoCompartilhada;
    private NavegacaoTabela navegacao;
    private boolean editorInteragido;
    private long sessaoEdicao;

    public DataCell(FormatadorData formatador, AtomicReference<String> digitacaoCompartilhada) {
        this.formatador = formatador;
        this.digitacaoCompartilhada = digitacaoCompartilhada;
        setAlignment(Pos.CENTER);
        editor.setPromptText("dd/mm/aaaa");
        editor.setPrefColumnCount(8);
        editor.setMinWidth(0);
        HBox.setHgrow(editor, Priority.ALWAYS);

        configurarCalendario();
        botaoCalendario.setFocusTraversable(false);
        botaoCalendario.getStyleClass().add("botao-calendario");
        botaoCalendario.setAccessibleText("Escolher data no calendário");
        botaoCalendario.setOnAction(evento -> abrirCalendario());
        StackPane areaCalendario = new StackPane(calendario, botaoCalendario);
        areaCalendario.setMinWidth(Region.USE_PREF_SIZE);

        container = new HBox(editor, areaCalendario);
        container.setAlignment(Pos.CENTER_LEFT);
        container.getStyleClass().add("editor-data");
        container.setMaxWidth(Double.MAX_VALUE);

        editor.addEventFilter(KeyEvent.KEY_TYPED, evento -> {
            if (!isEditing()) {
                return;
            }
            editorInteragido = true;
            String caractere = evento.getCharacter();
            if (caractere == null || caractere.length() != 1) {
                return;
            }
            char c = caractere.charAt(0);
            if (Character.isDigit(c)) {
                evento.consume();
                inserirDigitacao(String.valueOf(c));
            } else if (!Character.isISOControl(c)) {
                evento.consume();
            }
        });
        editor.addEventFilter(KeyEvent.KEY_PRESSED, evento -> {
            if (!isEditing()) {
                return;
            }
            editorInteragido = true;
            if ((evento.isControlDown() || evento.isMetaDown()) && evento.getCode() == KeyCode.V) {
                evento.consume();
                String colado = Clipboard.getSystemClipboard().getString();
                if (colado != null) {
                    inserirDigitacao(colado);
                }
            } else if (evento.getCode() == KeyCode.BACK_SPACE) {
                evento.consume();
                apagarDigitacao(true);
            } else if (evento.getCode() == KeyCode.DELETE) {
                evento.consume();
                apagarDigitacao(false);
            } else if (evento.getCode() == KeyCode.ESCAPE) {
                evento.consume();
                cancelEdit();
            } else if (evento.getCode() == KeyCode.ENTER) {
                evento.consume();
                if (tentarConfirmar() && navegacao != null) {
                    navegacao.mover(this, 1, 0);
                }
            } else if (evento.getCode() == KeyCode.TAB) {
                evento.consume();
                if (tentarConfirmar() && navegacao != null) {
                    navegacao.mover(this, 0, evento.isShiftDown() ? -1 : 1);
                }
            }
        });
        // Clique no campo posiciona o caret. O evento é consumido para não
        // chegar à célula e o TableView não cancelar nem reiniciar a edição.
        editor.addEventHandler(MouseEvent.MOUSE_PRESSED, evento -> {
            editorInteragido = true;
            evento.consume();
        });
        editor.focusedProperty().addListener((obs, tinhaFoco, temFoco) -> {
            if (!temFoco && isEditing() && !calendario.isShowing() && !tentarConfirmar()) {
                cancelEdit();
            }
        });
        // Clique único na célula abre a edição mesmo quando a linha ainda não
        // estava selecionada (o comportamento padrão do TableView só edita no
        // primeiro clique se a linha já estiver selecionada).
        addEventHandler(MouseEvent.MOUSE_CLICKED, evento -> {
            if (evento.getButton() != MouseButton.PRIMARY || isEditing() || isEmpty()
                    || evento.isShiftDown() || evento.isControlDown()
                    || evento.isMetaDown() || evento.isAltDown()
                    || getTableView() == null || getTableColumn() == null) {
                return;
            }
            getTableView().edit(getIndex(), getTableColumn());
        });
    }

    private void configurarCalendario() {
        calendario.setFocusTraversable(false);
        calendario.setMouseTransparent(true);
        calendario.setOpacity(0);
        calendario.setMinSize(1, 1);
        calendario.setPrefSize(1, 1);
        calendario.setMaxSize(1, 1);
        calendario.setEditable(false);
        calendario.getStyleClass().add("calendario-oculto");
        calendario.valueProperty().addListener((obs, antigo, novo) -> {
            if (novo != null && isEditing() && calendario.isShowing()) {
                commitEdit(novo);
            }
        });
        calendario.showingProperty().addListener((obs, antes, mostrando) -> {
            if (!mostrando && isEditing() && !editor.isFocused()) {
                editor.requestFocus();
            }
        });
    }

    public void setNavegacao(NavegacaoTabela navegacao) {
        this.navegacao = navegacao;
    }

    private void abrirCalendario() {
        if (!isEditing() || calendario.isShowing()) {
            return;
        }
        LocalDate base = formatador.parse(editor.getText()).orElse(getItem());
        calendario.setValue(base);
        calendario.show();
    }

    private void inserirDigitacao(String bruto) {
        if (bruto == null) {
            return;
        }
        int inicioSelecao = editor.getSelection().getStart();
        int fimSelecao = editor.getSelection().getEnd();
        FormatadorData.ResultadoInsercao resultado = FormatadorData.inserir(
                editor.getText(), inicioSelecao, fimSelecao, bruto);
        if (resultado == null) {
            return;
        }
        editor.setText(resultado.texto());
        int posicao = FormatadorData.posicaoAposDigitos(resultado.texto(), resultado.digitosAntesDoCaret());
        editor.selectRange(posicao, posicao);
        marcarInvalido(formatador.parse(resultado.texto()).isEmpty());
    }

    private void apagarDigitacao(boolean paraTras) {
        int inicioSelecao = editor.getSelection().getStart();
        int fimSelecao = editor.getSelection().getEnd();
        FormatadorData.ResultadoInsercao resultado = FormatadorData.apagar(
                editor.getText(), inicioSelecao, fimSelecao, paraTras);
        if (resultado == null) {
            return;
        }
        editor.setText(resultado.texto());
        int posicao = FormatadorData.posicaoAposDigitos(resultado.texto(), resultado.digitosAntesDoCaret());
        editor.selectRange(posicao, posicao);
        marcarInvalido(!resultado.texto().isBlank() && formatador.parse(resultado.texto()).isEmpty());
    }

    private void caretNoFim() {
        editor.selectRange(editor.getText().length(), editor.getText().length());
    }

    @Override
    public void startEdit() {
        if (isEmpty()) {
            return;
        }
        super.startEdit();
        sessaoEdicao++;
        long sessao = sessaoEdicao;
        setText(null);
        setGraphic(container);
        editorInteragido = false;
        String digitacaoPendente = digitacaoCompartilhada.getAndSet(null);
        if (digitacaoPendente != null) {
            String mascarado = FormatadorData.mascarar(digitacaoPendente);
            editor.setText(mascarado != null ? mascarado : "");
        } else {
            editor.setText(formatador.formatar(getItem()));
        }
        caretNoFim();
        marcarInvalido(false);
        editor.requestFocus();
        Platform.runLater(() -> {
            if (!isEditing() || sessao != sessaoEdicao || calendario.isShowing()) {
                return;
            }
            if (!editor.isFocused()) {
                editor.requestFocus();
            }
            // A skin pode selecionar tudo ao ganhar foco. Só recoloca o caret
            // no fim se o usuário ainda não clicou nem digitou no editor.
            if (!editorInteragido) {
                caretNoFim();
            }
        });
    }

    @Override
    public void cancelEdit() {
        super.cancelEdit();
        sessaoEdicao++;
        fecharPopup();
        editorInteragido = false;
        marcarInvalido(false);
        setText(getItem() == null ? null : formatador.formatar(getItem()));
        setGraphic(null);
    }

    @Override
    public void commitEdit(LocalDate novaData) {
        super.commitEdit(novaData);
        sessaoEdicao++;
        fecharPopup();
        editorInteragido = false;
        marcarInvalido(false);
        setText(novaData == null ? null : formatador.formatar(novaData));
        setGraphic(null);
    }

    private void fecharPopup() {
        if (calendario.isShowing()) {
            calendario.hide();
        }
    }

    /** Só confirma com data válida digitada ou escolhida; inválida fica em edição. */
    private boolean tentarConfirmar() {
        if (!isEditing()) {
            return false;
        }
        Optional<LocalDate> data = formatador.parse(editor.getText());
        if (data.isEmpty()) {
            marcarInvalido(true);
            return false;
        }
        commitEdit(data.get());
        return true;
    }

    private void marcarInvalido(boolean invalido) {
        if (invalido) {
            if (!editor.getStyleClass().contains("data-invalida")) {
                editor.getStyleClass().add("data-invalida");
            }
        } else {
            editor.getStyleClass().remove("data-invalida");
        }
    }

    @Override
    protected void updateItem(LocalDate item, boolean vazio) {
        super.updateItem(item, vazio);
        if (vazio || item == null) {
            setText(null);
            setGraphic(null);
        } else if (isEditing()) {
            setText(null);
            setGraphic(container);
        } else {
            setText(formatador.formatar(item));
            setGraphic(null);
        }
    }
}
