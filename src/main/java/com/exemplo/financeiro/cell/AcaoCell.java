package com.exemplo.financeiro.cell;

import com.exemplo.financeiro.viewmodel.vo.LancamentoVO;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;

import java.util.function.Consumer;

/** Botão de excluir na própria linha; usa o item da célula, sem depender da seleção. */
public class AcaoCell extends TableCell<LancamentoVO, Void> {

    private final Button botao = new Button("Excluir");
    private final Consumer<LancamentoVO> aoExcluir;

    public AcaoCell(Consumer<LancamentoVO> aoExcluir) {
        this.aoExcluir = aoExcluir;
        botao.getStyleClass().add("botao-excluir-linha");
        setAlignment(Pos.CENTER);
        botao.setOnAction(evento -> {
            int indice = getIndex();
            if (indice >= 0 && indice < getTableView().getItems().size()) {
                LancamentoVO linha = getTableView().getItems().get(indice);
                if (linha != null) {
                    aoExcluir.accept(linha);
                }
            }
        });
    }

    @Override
    protected void updateItem(Void item, boolean vazio) {
        super.updateItem(item, vazio);
        boolean semLinha = vazio || getIndex() < 0 || getTableView() == null
                || getIndex() >= getTableView().getItems().size()
                || getTableView().getItems().get(getIndex()) == null;
        setGraphic(semLinha ? null : botao);
    }

    @Override
    public void updateIndex(int indice) {
        super.updateIndex(indice);
        if (indice < 0) {
            setGraphic(null);
        }
    }
}
