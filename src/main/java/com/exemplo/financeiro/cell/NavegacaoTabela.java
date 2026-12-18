package com.exemplo.financeiro.cell;

import javafx.scene.control.TableCell;

/** Move a edição para outra célula após confirmar a atual (Tab/Enter). */
@FunctionalInterface
public interface NavegacaoTabela {
    void mover(TableCell<?, ?> celula, int deltaLinha, int deltaColuna);
}
