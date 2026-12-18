package com.exemplo.financeiro.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Totais calculados pelo serviço a partir dos lançamentos. */
public record Totais(BigDecimal totalEntradas, BigDecimal totalSaidas, BigDecimal saldoFinal) {

    public Totais {
        totalEntradas = normalizar(totalEntradas);
        totalSaidas = normalizar(totalSaidas);
        saldoFinal = normalizar(saldoFinal);
    }

    private static BigDecimal normalizar(BigDecimal valor) {
        return valor == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : valor.setScale(2, RoundingMode.HALF_UP);
    }
}
