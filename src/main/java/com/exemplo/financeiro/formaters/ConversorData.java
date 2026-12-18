package com.exemplo.financeiro.formaters;

import javafx.util.StringConverter;

import java.time.LocalDate;

/** Conversor do DatePicker: formato fixo dd/MM/yyyy, independente do locale do sistema. */
public class ConversorData extends StringConverter<LocalDate> {

    private final FormatadorData formatador;

    public ConversorData(FormatadorData formatador) {
        this.formatador = formatador;
    }

    @Override
    public String toString(LocalDate data) {
        return formatador.formatar(data);
    }

    @Override
    public LocalDate fromString(String texto) {
        return formatador.parse(texto).orElse(null);
    }
}
