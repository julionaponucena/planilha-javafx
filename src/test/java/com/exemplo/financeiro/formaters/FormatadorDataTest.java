package com.exemplo.financeiro.formaters;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormatadorDataTest {

    private final FormatadorData formatador = new FormatadorData();
    private final ConversorData conversor = new ConversorData(formatador);

    @ParameterizedTest
    @CsvSource({
            "'01/01/2026', 2026-01-01",
            "'01012026', 2026-01-01",
            "'010126', 2026-01-01",
            "'1/1/26', 2026-01-01",
            "'1/1/2026', 2026-01-01",
            "'31/12/2026', 2026-12-31",
            "'29022024', 2024-02-29"
    })
    void parseAceitaDigitacaoFlexivel(String texto, LocalDate esperado) {
        assertEquals(esperado, formatador.parse(texto).orElseThrow());
    }

    @Test
    void parseSemAnoUsaAnoAtual() {
        LocalDate esperado = LocalDate.of(Year.now().getValue(), 1, 1);
        assertEquals(esperado, formatador.parse("01/01").orElseThrow());
    }

    @ParameterizedTest
    @CsvSource({
            "'31/02/2026'",
            "'29022026'",
            "'00/01/2026'",
            "'01/13/2026'",
            "'abc'",
            "''",
            "'0101202'",
            "'01/01/202'"
    })
    void parseRejeitaDataInexistente(String texto) {
        assertTrue(formatador.parse(texto).isEmpty(), texto);
        assertTrue(formatador.parse(null).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "'01012026', '01/01/2026'",
            "'01', '01'",
            "'0101', '01/01'",
            "'01012', '01/01/2'",
            "'01/01/2026', '01/01/2026'",
            "'', ''"
    })
    void mascaraInsereBarras(String bruto, String esperado) {
        assertEquals(esperado, FormatadorData.mascarar(bruto));
    }

    @ParameterizedTest
    @CsvSource({
            "'01a01'",
            "'010120269'"
    })
    void mascaraRejeitaDigitacaoInvalida(String bruto) {
        assertNull(FormatadorData.mascarar(bruto), bruto);
    }

    @Test
    void inserirRemascaraSobreSelecaoECaret() {
        // Substituir tudo (primeira digitação apos abrir edição).
        var r1 = FormatadorData.inserir("11/12/2026", 0, 10, "0");
        assertEquals("0", r1.texto());
        assertEquals(1, r1.digitosAntesDoCaret());
        // Inserir no fim.
        var r2 = FormatadorData.inserir("01/01/202", 9, 9, "6");
        assertEquals("01/01/2026", r2.texto());
        assertEquals(8, r2.digitosAntesDoCaret());
        // Inserir com barras digitadas junto (colar).
        var r3 = FormatadorData.inserir("", 0, 0, "01/01/2026");
        assertEquals("01/01/2026", r3.texto());
        // Colar com letras: so os digitos contam.
        var r4 = FormatadorData.inserir("", 0, 0, " 01012026 ");
        assertEquals("01/01/2026", r4.texto());
    }

    @Test
    void inserirSobrescreveDigitoDoCaretEmDataCompleta() {
        // Caret apos "01" (posicao 2): digitar '9' sobrescreve o '0' do mes.
        var r = FormatadorData.inserir("01/01/2026", 2, 2, "9");
        assertEquals("01/91/2026", r.texto());
        assertEquals(3, r.digitosAntesDoCaret());
    }

    @Test
    void inserirRejeitaPassarDeOitoDigitos() {
        assertNull(FormatadorData.inserir("01/01/2026", 10, 10, "7"));
        assertNull(FormatadorData.inserir("", 0, 0, "010120269"));
    }

    @Test
    void apagarRemoveDigitosERemascara() {
        var r1 = FormatadorData.apagar("01/01/2026", 10, 10, true);
        assertEquals("01/01/202", r1.texto());
        assertEquals(7, r1.digitosAntesDoCaret());
        var r2 = FormatadorData.apagar("01/01/2026", 0, 0, false);
        assertEquals("10/12/026", r2.texto());
        var r3 = FormatadorData.apagar("01/01/2026", 0, 10, true);
        assertEquals("", r3.texto());
        assertNull(FormatadorData.apagar("01/01/2026", 0, 0, true));
        assertNull(FormatadorData.apagar("01/01/2026", 10, 10, false));
    }

    @Test
    void conversorUsaFormatoFixo() {
        assertEquals("01/01/2026", conversor.toString(LocalDate.of(2026, 1, 1)));
        assertEquals(LocalDate.of(2026, 1, 1), conversor.fromString("01012026"));
        assertNull(conversor.fromString("31/02/2026"));
        assertEquals("", conversor.toString(null));
    }

    @Test
    void caretIgnoraBarras() {
        assertEquals(2, FormatadorData.posicaoAposDigitos("01/01/2026", 2));
        assertEquals(5, FormatadorData.posicaoAposDigitos("01/01/2026", 4));
        assertEquals(10, FormatadorData.posicaoAposDigitos("01/01/2026", 8));
    }
}
