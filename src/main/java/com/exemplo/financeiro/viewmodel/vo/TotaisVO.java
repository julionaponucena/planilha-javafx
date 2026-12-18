package com.exemplo.financeiro.viewmodel.vo;

import com.exemplo.financeiro.formaters.FormatadorMoeda;
import com.exemplo.financeiro.service.Totais;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Resumo observável da tela como record: valores numéricos, textos
 * formatados para binding direto nos labels e flag de saldo negativo.
 *
 * <p>Imutabilidade rasa: componentes são finais, conteúdo das properties
 * muda via {@link #atualizar(Totais, FormatadorMoeda)}, chamada somente
 * por {@code PlanilhaViewModel}.
 */
public record TotaisVO(
        ObjectProperty<BigDecimal> totalEntradas,
        ObjectProperty<BigDecimal> totalSaidas,
        ObjectProperty<BigDecimal> saldoFinal,
        BooleanProperty saldoNegativo,
        StringProperty totalEntradasTexto,
        StringProperty totalSaidasTexto,
        StringProperty saldoFinalTexto) {

    public TotaisVO {
        if (totalEntradas == null) {
            totalEntradas = new SimpleObjectProperty<>(null, "totalEntradas", zero());
        } else if (totalEntradas.get() == null) {
            totalEntradas.set(zero());
        }
        if (totalSaidas == null) {
            totalSaidas = new SimpleObjectProperty<>(null, "totalSaidas", zero());
        } else if (totalSaidas.get() == null) {
            totalSaidas.set(zero());
        }
        if (saldoFinal == null) {
            saldoFinal = new SimpleObjectProperty<>(null, "saldoFinal", zero());
        } else if (saldoFinal.get() == null) {
            saldoFinal.set(zero());
        }
        if (saldoNegativo == null) {
            saldoNegativo = new SimpleBooleanProperty(null, "saldoNegativo", false);
        }
        if (totalEntradasTexto == null) {
            totalEntradasTexto = new SimpleStringProperty(null, "totalEntradasTexto", "");
        }
        if (totalSaidasTexto == null) {
            totalSaidasTexto = new SimpleStringProperty(null, "totalSaidasTexto", "");
        }
        if (saldoFinalTexto == null) {
            saldoFinalTexto = new SimpleStringProperty(null, "saldoFinalTexto", "");
        }
    }

    public static TotaisVO vazio() {
        return new TotaisVO(
                new SimpleObjectProperty<>(null, "totalEntradas", zero()),
                new SimpleObjectProperty<>(null, "totalSaidas", zero()),
                new SimpleObjectProperty<>(null, "saldoFinal", zero()),
                new SimpleBooleanProperty(null, "saldoNegativo", false),
                new SimpleStringProperty(null, "totalEntradasTexto", ""),
                new SimpleStringProperty(null, "totalSaidasTexto", ""),
                new SimpleStringProperty(null, "saldoFinalTexto", ""));
    }

    public void atualizar(Totais totais, FormatadorMoeda formatadorMoeda) {
        Objects.requireNonNull(totais, "totais");
        Objects.requireNonNull(formatadorMoeda, "formatadorMoeda");
        totalEntradas.set(totais.totalEntradas());
        totalSaidas.set(totais.totalSaidas());
        saldoFinal.set(totais.saldoFinal());
        saldoNegativo.set(totais.saldoFinal().signum() < 0);
        totalEntradasTexto.set(formatadorMoeda.formatar(totais.totalEntradas()));
        totalSaidasTexto.set(formatadorMoeda.formatar(totais.totalSaidas()));
        saldoFinalTexto.set(formatadorMoeda.formatar(totais.saldoFinal()));
    }

    public BigDecimal getTotalEntradas() {
        return totalEntradas.get();
    }

    public BigDecimal getTotalSaidas() {
        return totalSaidas.get();
    }

    public BigDecimal getSaldoFinal() {
        return saldoFinal.get();
    }

    public boolean isSaldoNegativo() {
        return saldoNegativo.get();
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
