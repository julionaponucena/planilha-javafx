package com.exemplo.financeiro.formaters;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Formata valores como moeda em pt-BR. */
public class FormatadorMoeda {

    private final NumberFormat moeda =
            NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));

    public String formatar(BigDecimal valor) {
        return moeda.format(valor == null ? BigDecimal.ZERO : valor);
    }
}
