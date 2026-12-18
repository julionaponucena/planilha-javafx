package com.exemplo.financeiro.cell;

import com.exemplo.financeiro.viewmodel.vo.LancamentoVO;
import javafx.application.Platform;
import javafx.scene.control.TableCell;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.concurrent.atomic.AtomicReference;

/** Célula editável de descrição, com o mesmo fluxo Tab/Enter das demais. */
public class DescricaoCell extends TableCell<LancamentoVO, String> {

    private final TextField editor = new TextField();
    private final AtomicReference<String> digitacaoCompartilhada;
    private NavegacaoTabela navegacao;
    private boolean digitacaoRecemAberta;

    public DescricaoCell(AtomicReference<String> digitacaoCompartilhada) {
        this.digitacaoCompartilhada = digitacaoCompartilhada;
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
            if (temFoco && digitacaoRecemAberta) {
                digitacaoRecemAberta = false;
                Platform.runLater(this::caretNoFim);
            }
            if (!temFoco && isEditing()) {
                tentarConfirmar();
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
            editor.setText(digitacao);
            digitacaoRecemAberta = true;
            caretNoFim();
            Platform.runLater(this::caretNoFim);
        } else {
            editor.setText(getItem());
            editor.selectAll();
        }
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
        setText(getItem());
        setGraphic(null);
    }

    @Override
    public void commitEdit(String novoTexto) {
        super.commitEdit(novoTexto);
        setText(novoTexto);
        setGraphic(null);
    }

    private boolean tentarConfirmar() {
        if (!isEditing()) {
            return false;
        }
        commitEdit(editor.getText());
        return true;
    }

    @Override
    protected void updateItem(String item, boolean vazio) {
        super.updateItem(item, vazio);
        if (vazio || item == null) {
            setText(null);
            setGraphic(null);
        } else if (isEditing()) {
            setText(null);
            setGraphic(editor);
        } else {
            setText(item);
            setGraphic(null);
        }
    }
}
