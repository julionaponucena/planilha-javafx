package com.exemplo.financeiro.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Uma linha da planilha. Modelo puro: sem JavaFX e sem persistência.
 */
public class Lancamento {

    private LocalDate data;
    private String descricao;
    private BigDecimal valor;

    public Lancamento() {
        this(null, "", BigDecimal.ZERO);
    }

    public Lancamento(LocalDate data, String descricao, BigDecimal valor) {
        setData(data);
        setDescricao(descricao);
        setValor(valor);
    }

    public LocalDate getData() {
        return data;
    }

    public void setData(LocalDate data) {
        this.data = data;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao == null ? "" : descricao;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : valor.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String toString() {
        return data + " | " + descricao + " | " + valor;
    }
}
