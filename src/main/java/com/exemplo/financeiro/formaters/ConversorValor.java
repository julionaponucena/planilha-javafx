package com.exemplo.financeiro.formaters;

import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Optional;

/**
 * Converte entre número e texto editável da célula de valor.
 *
 * <p>Regra de sinal (mantida): {@code +} explícito é entrada (positivo);
 * {@code -} ou nenhum sinal é saída (negativo). Zero é neutro.
 */
public class ConversorValor extends StringConverter<BigDecimal> {

    private static final int MAX_DIGITOS = 14;
    private final DecimalFormat formatoDecimal;

    public ConversorValor() {
        DecimalFormatSymbols simbolos = DecimalFormatSymbols.getInstance(Locale.of("pt", "BR"));
        formatoDecimal = new DecimalFormat("#,##0.00", simbolos);
    }

    @Override
    public String toString(BigDecimal numero) {
        if (numero == null) {
            return "";
        }
        BigDecimal normalizado = numero.setScale(2, RoundingMode.HALF_UP);
        String texto = formatoDecimal.format(normalizado.abs());
        if (normalizado.signum() > 0) {
            return "+" + texto;
        }
        if (normalizado.signum() < 0) {
            return "-" + texto;
        }
        return texto;
    }

    @Override
    public BigDecimal fromString(String texto) {
        // Compatibilidade: conversão automática nunca lança exceção nem retorna nula.
        return parse(texto).orElse(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * Parse estrito usado na confirmação da edição: vazio, só sinal ou texto
     * inválido retornam {@link Optional#empty()} — nunca zero silencioso.
     * Aceita {@code 123,45} / {@code 123.45} / {@code R$ 1.234,56}.
     */
    public Optional<BigDecimal> parse(String texto) {
        String mascarado = mascararCentavos(texto);
        if (mascarado == null || !contemDigito(mascarado)) {
            return Optional.empty();
        }
        boolean positivoExplicito = mascarado.startsWith("+");
        String limpo = mascarado.replaceFirst("^[+-]", "")
                .replace(".", "")
                .replace(',', '.');
        try {
            BigDecimal valor = new BigDecimal(limpo).setScale(2, RoundingMode.HALF_UP).abs();
            return Optional.of(positivoExplicito ? valor : valor.negate());
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /**
     * Máscara de centavos crescentes: todos os dígitos do texto (ignorando
     * sinal, separadores e {@code R$}) formam um inteiro de centavos —
     * {@code 5} → {@code 0,05}, {@code 12345} → {@code 123,45}. Apagar um
     * dígito desloca os centavos para a direita naturalmente.
     * Retorna {@code null} para rejeitar a digitação (letra ou mais de
     * {@value #MAX_DIGITOS} dígitos).
     */
    public static String mascararCentavos(String bruto) {
        if (bruto == null) {
            return "";
        }
        String texto = bruto.trim();
        // O último sinal (+/-) em qualquer posição define a entrada/saída:
        // com o caret no fim, digitar '+' marca entrada sem reposicionar.
        String sinal = "";
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '+' || c == '-') {
                sinal = String.valueOf(c);
            }
            boolean permitido = Character.isDigit(c) || c == '.' || c == ',' || c == '+' || c == '-'
                    || c == 'R' || c == '$' || Character.isWhitespace(c) || c == '\u00a0';
            if (!permitido) {
                return null;
            }
        }
        String digitos = somenteDigitos(texto);
        if (digitos.isEmpty()) {
            return sinal;
        }
        if (digitos.length() > MAX_DIGITOS) {
            return null;
        }
        String preenchidos = digitos.length() < 3 ? "0".repeat(3 - digitos.length()) + digitos : digitos;
        String inteiros = removerZerosEsquerda(preenchidos.substring(0, preenchidos.length() - 2));
        String centavos = preenchidos.substring(preenchidos.length() - 2);
        return sinal + comMilhar(inteiros) + "," + centavos;
    }

    private static boolean contemDigito(String texto) {
        return texto.chars().anyMatch(Character::isDigit);
    }

    private static String somenteDigitos(String texto) {
        StringBuilder resultado = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (Character.isDigit(c)) {
                resultado.append(c);
            }
        }
        return resultado.toString();
    }

    private static String removerZerosEsquerda(String digitos) {
        int inicio = 0;
        while (inicio < digitos.length() - 1 && digitos.charAt(inicio) == '0') {
            inicio++;
        }
        return digitos.substring(inicio);
    }

    private static String comMilhar(String digitos) {
        StringBuilder resultado = new StringBuilder();
        for (int i = 0; i < digitos.length(); i++) {
            if (i > 0 && (digitos.length() - i) % 3 == 0) {
                resultado.append('.');
            }
            resultado.append(digitos.charAt(i));
        }
        return resultado.toString();
    }

    /** Caret após recompor a máscara: conta apenas dígitos, ignora sinal/separadores. */
    public static int posicaoAposDigitos(String texto, int quantidadeDigitos) {
        if (quantidadeDigitos <= 0) {
            return texto.startsWith("+") || texto.startsWith("-") ? 1 : 0;
        }
        int encontrados = 0;
        for (int i = 0; i < texto.length(); i++) {
            if (Character.isDigit(texto.charAt(i))) {
                encontrados++;
                if (encontrados == quantidadeDigitos) {
                    return i + 1;
                }
            }
        }
        return texto.length();
    }

    /** Quantos dígitos há no trecho (para mapear o caret antes da máscara). */
    public static int contarDigitos(String texto) {
        int total = 0;
        for (int i = 0; i < texto.length(); i++) {
            if (Character.isDigit(texto.charAt(i))) {
                total++;
            }
        }
        return total;
    }
}
