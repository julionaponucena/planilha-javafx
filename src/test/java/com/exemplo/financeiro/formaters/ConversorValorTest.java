package com.exemplo.financeiro.formaters;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConversorValorTest {

    private final ConversorValor conversor = new ConversorValor();

    private BigDecimal valor(String texto) {
        return new BigDecimal(texto).setScale(2, RoundingMode.HALF_UP);
    }

    @Test
    void exibeSinalEMilharNaEdicao() {
        assertEquals("+1.234,56", conversor.toString(valor("1234.56")));
        assertEquals("-1.234,56", conversor.toString(valor("-1234.56")));
        assertEquals("0,00", conversor.toString(valor("0")));
        assertEquals("", conversor.toString(null));
    }

    @ParameterizedTest
    @CsvSource({
            "'+100,00', 100.00",
            "'-100,00', -100.00",
            "'100,00', -100.00",
            "'100', -1.00",
            "'1.234,56', -1234.56",
            "'+1.234,56', 1234.56",
            "'R$ 1.234,56', -1234.56",
            "'12.34', -12.34",
            "'1.234', -12.34",
            "'1234,5', -123.45",
            "'0,50', -0.50",
            "'+0,50', 0.50"
    })
    void parseMantemRegraDeSinal(String texto, String esperado) {
        assertEquals(valor(esperado), conversor.parse(texto).orElseThrow());
    }

    @ParameterizedTest
    @CsvSource({
            "''",
            "'+'",
            "'-'",
            "'abc'",
            "'12a34'"
    })
    void parseInvalidoNaoViraZero(String texto) {
        assertTrue(conversor.parse(texto).isEmpty(), texto);
    }

    @Test
    void fromStringCompativelNuncaNulo() {
        assertEquals(valor("0"), conversor.fromString(""));
        assertEquals(valor("0"), conversor.fromString(null));
        assertEquals(valor("0"), conversor.fromString("xyz"));
        assertEquals(valor("-10.50"), conversor.fromString("10,50"));
    }

    @ParameterizedTest
    @CsvSource({
            "'5', '0,05'",
            "'12', '0,12'",
            "'123', '1,23'",
            "'1234', '12,34'",
            "'12345', '123,45'",
            "'123456', '1.234,56'",
            "'+12345', '+123,45'",
            "'-12345', '-123,45'",
            "'1.234,56', '1.234,56'",
            "'123,4', '12,34'",
            "'001', '0,01'",
            "'0,00+', '+0,00'",
            "'123-45', '-123,45'",
            "'-123+456', '+1.234,56'",
            "'+', '+'",
            "'', ''"
    })
    void mascaraCentavosFormataAoDigitar(String bruto, String esperado) {
        assertEquals(esperado, ConversorValor.mascararCentavos(bruto));
    }

    @Test
    void digitarEmSequenciaConstroiCentavosDepoisReais() {
        String texto = "";
        String[] esperado = {"0,05", "0,50", "5,00", "50,00", "500,00", "5.000,00"};
        String sequencia = "500000";
        for (int i = 0; i < sequencia.length(); i++) {
            texto = ConversorValor.mascararCentavos(texto + sequencia.charAt(i));
            assertEquals(esperado[i], texto, "passo " + i);
        }
        // Backspace: candidato pierde o ultimo digito e os centavos deslocam.
        assertEquals("500,00", ConversorValor.mascararCentavos(texto.substring(0, texto.length() - 1)));
    }

    @ParameterizedTest
    @CsvSource({
            "'12a34'",
            "'123456789012345'"
    })
    void mascaraCentavosRejeitaDigitacaoInvalida(String bruto) {
        assertNull(ConversorValor.mascararCentavos(bruto), bruto);
    }

    @Test
    void caretIgnoraSeparadores() {
        assertEquals(1, ConversorValor.posicaoAposDigitos("+1.234,56", 0));
        assertEquals(2, ConversorValor.posicaoAposDigitos("+1.234,56", 1));
        assertEquals(6, ConversorValor.posicaoAposDigitos("+1.234,56", 4));
        assertEquals(9, ConversorValor.posicaoAposDigitos("+1.234,56", 6));
    }
}
