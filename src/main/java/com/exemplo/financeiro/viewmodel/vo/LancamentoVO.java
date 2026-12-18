package com.exemplo.financeiro.viewmodel.vo;

import com.exemplo.financeiro.model.Lancamento;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Linha editável da tela como record. Concentra as properties JavaFX de um
 * lançamento; o domínio permanece em {@link Lancamento}, sem JavaFX.
 *
 * <p>Imutabilidade rasa: componentes do record são finais, mas o conteúdo
 * das properties é mutável, necessário para edição de célula in-place.
 * Cada VO possui as próprias instances de property; nunca compartilhá-las
 * entre VOs. O par VO ↔ domínio fica em {@code PlanilhaViewModel}.
 */
public record LancamentoVO(
        ObjectProperty<LocalDate> data,
        StringProperty descricao,
        ObjectProperty<BigDecimal> valor) {

    public LancamentoVO {
        if (data == null) {
            data = new SimpleObjectProperty<>(null, "data", null);
        }
        if (descricao == null) {
            descricao = new SimpleStringProperty(null, "descricao", "");
        } else if (descricao.get() == null) {
            descricao.set("");
        }
        if (valor == null) {
            valor = new SimpleObjectProperty<>(null, "valor", zero());
        } else {
            valor.set(normalizar(valor.get()));
        }
    }

    public static LancamentoVO from(Lancamento lancamento) {
        Objects.requireNonNull(lancamento, "lancamento");
        return new LancamentoVO(
                new SimpleObjectProperty<>(null, "data", lancamento.getData()),
                new SimpleStringProperty(null, "descricao", lancamento.getDescricao()),
                new SimpleObjectProperty<>(null, "valor", lancamento.getValor()));
    }

    public ObjectProperty<LocalDate> dataProperty() {
        return data;
    }

    public LocalDate getData() {
        return data.get();
    }

    public void setData(LocalDate data) {
        this.data.set(data);
    }

    public StringProperty descricaoProperty() {
        return descricao;
    }

    public String getDescricao() {
        return descricao.get();
    }

    public void setDescricao(String descricao) {
        this.descricao.set(descricao == null ? "" : descricao);
    }

    public ObjectProperty<BigDecimal> valorProperty() {
        return valor;
    }

    public BigDecimal getValor() {
        return valor.get();
    }

    public void setValor(BigDecimal valor) {
        this.valor.set(normalizar(valor));
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal normalizar(BigDecimal valor) {
        return valor == null ? zero() : valor.setScale(2, RoundingMode.HALF_UP);
    }
}
