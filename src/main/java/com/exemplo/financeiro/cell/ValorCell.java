package com.exemplo.financeiro.cell;

import com.exemplo.financeiro.formaters.ConversorValor;
import com.exemplo.financeiro.formaters.FormatadorMoeda;
import com.exemplo.financeiro.viewmodel.vo.LancamentoVO;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.TableCell;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/** Célula editável de valor: máscara pt-BR ao vivo, verde se positivo, vermelha se negativo. */
public class ValorCell extends TableCell<LancamentoVO, BigDecimal> {

    private final TextField editor = new TextField();
    private final ConversorValor conversor;
    private final FormatadorMoeda formatadorMoeda;
    private final AtomicReference<String> digitacaoCompartilhada;
    private NavegacaoTabela navegacao;
    private boolean digitacaoRecemAberta;

    public ValorCell(ConversorValor conversor, FormatadorMoeda formatadorMoeda,
                     AtomicReference<String> digitacaoCompartilhada) {
        this.conversor = conversor;
        this.formatadorMoeda = formatadorMoeda;
        this.digitacaoCompartilhada = digitacaoCompartilhada;
        setAlignment(Pos.CENTER_RIGHT);
        editor.setAlignment(Pos.CENTER_RIGHT);
        editor.setPromptText("+ entrada / sem sinal = saída");
        editor.setTextFormatter(new TextFormatter<>(mudanca -> {
            String bruto = mudanca.getControlNewText();
            String mascarado = ConversorValor.mascararCentavos(bruto);
            if (mascarado == null) {
                return null;
            }
            if (!mascarado.equals(bruto)) {
                int ateCaret = Math.min(mudanca.getCaretPosition(), bruto.length());
                int digitosAntes = ConversorValor.contarDigitos(bruto.substring(0, ateCaret));
                boolean substituiuTudo = mudanca.getRangeStart() == 0
                        && mudanca.getRangeEnd() == mudanca.getControlText().length()
                        && !mudanca.getControlText().isEmpty();
                mudanca.setRange(0, mudanca.getControlText().length());
                mudanca.setText(mascarado);
                int posicao = substituiuTudo ? mascarado.length()
                        : ConversorValor.posicaoAposDigitos(mascarado, digitosAntes);
                mudanca.selectRange(posicao, posicao);
            }
            return mudanca;
        }));
        // Filter (captura): intercepta Tab antes da skin do TextField mover o foco.
        editor.addEventFilter(KeyEvent.KEY_PRESSED, evento -> {
            if (evento.getCode() == KeyCode.ESCAPE) {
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
        editor.focusedProperty().addListener((obs, tinhaFoco, temFoco) -> {
            if (temFoco && isEditing()) {
                // A skin seleciona tudo ao ganhar foco; recolocar o caret no fim
                // para o próximo caractere continuar o que já foi digitado.
                digitacaoRecemAberta = false;
                Platform.runLater(this::caretNoFim);
            }
            if (!temFoco && isEditing() && !tentarConfirmar()) {
                cancelEdit();
            }
        });
    }

    public void setNavegacao(NavegacaoTabela navegacao) {
        this.navegacao = navegacao;
    }

    @Override
    public void startEdit() {
        if (isEmpty()) {
            return;
        }
        super.startEdit();
        setText(null);
        setGraphic(editor);
        String digitacao = digitacaoCompartilhada.getAndSet(null);
        if (digitacao != null) {
            // Tipo-para-editar acrescenta deslocando, como o resto da edição em centavos.
            String combinado = conversor.toString(getItem()) + digitacao;
            String mascarado = ConversorValor.mascararCentavos(combinado);
            editor.setText(mascarado != null ? mascarado : conversor.toString(getItem()));
        } else {
            editor.setText(conversor.toString(getItem()));
        }
        // Sempre caret no fim (sem seleção): digitar acrescenta em centavos.
        // A skin pode selecionar tudo ao focar; o listener de foco recoloca depois.
        digitacaoRecemAberta = true;
        caretNoFim();
        Platform.runLater(this::caretNoFim);
        marcarInvalido(false);
        editor.requestFocus();
    }

    private void caretNoFim() {
        if (isEditing()) {
            editor.selectRange(editor.getText().length(), editor.getText().length());
        }
    }

    @Override
    public void cancelEdit() {
        digitacaoRecemAberta = false;
        super.cancelEdit();
        marcarInvalido(false);
        setText(getItem() == null ? null : formatadorMoeda.formatar(getItem()));
        setGraphic(null);
    }

    @Override
    public void commitEdit(BigDecimal novoValor) {
        super.commitEdit(novoValor);
        marcarInvalido(false);
        atualizarExibicao(novoValor);
        setGraphic(null);
    }

    /** Só confirma com número válido; inválido fica em edição, sinalizado. */
    private boolean tentarConfirmar() {
        if (!isEditing()) {
            return false;
        }
        Optional<BigDecimal> valor = conversor.parse(editor.getText());
        if (valor.isEmpty()) {
            marcarInvalido(true);
            return false;
        }
        commitEdit(valor.get());
        return true;
    }

    private void marcarInvalido(boolean invalido) {
        if (invalido) {
            if (!editor.getStyleClass().contains("valor-invalido")) {
                editor.getStyleClass().add("valor-invalido");
            }
        } else {
            editor.getStyleClass().remove("valor-invalido");
        }
    }

    private void atualizarExibicao(BigDecimal valor) {
        getStyleClass().removeAll("valor-positivo", "valor-negativo");
        if (valor == null) {
            setText(null);
            return;
        }
        setText(formatadorMoeda.formatar(valor));
        if (valor.signum() > 0) {
            getStyleClass().add("valor-positivo");
        } else if (valor.signum() < 0) {
            getStyleClass().add("valor-negativo");
        }
    }

    @Override
    protected void updateItem(BigDecimal item, boolean vazio) {
        super.updateItem(item, vazio);
        if (vazio || item == null) {
            setText(null);
            setGraphic(null);
        } else if (isEditing()) {
            setText(null);
            setGraphic(editor);
        } else {
            atualizarExibicao(item);
            setGraphic(null);
        }
    }
}
