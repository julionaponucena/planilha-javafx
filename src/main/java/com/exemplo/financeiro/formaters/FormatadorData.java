package com.exemplo.financeiro.formaters;

import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Optional;

/** Formata datas como dd/MM/yyyy e reconhece digitação flexível. */
public class FormatadorData {

    private final DateTimeFormatter formato =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    public String formatar(LocalDate data) {
        return data == null ? "" : formato.format(data);
    }

    /**
     * Parse flexível da digitação: {@code dd/MM/yyyy}, {@code d/M/yy},
     * {@code dd/MM} (ano atual), 8 dígitos {@code ddMMyyyy} ou 6 {@code ddMMyy}.
     * Data inexistente (31/02, 00/01) retorna vazio — nunca uma data chutada.
     */
    public Optional<LocalDate> parse(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        String limpo = texto.trim();
        try {
            if (limpo.contains("/")) {
                return parseComBarras(limpo);
            }
            for (char c : limpo.toCharArray()) {
                if (!Character.isDigit(c)) {
                    return Optional.empty();
                }
            }
            if (limpo.length() == 8) {
                int dia = Integer.parseInt(limpo.substring(0, 2));
                int mes = Integer.parseInt(limpo.substring(2, 4));
                int ano = Integer.parseInt(limpo.substring(4, 8));
                return Optional.of(LocalDate.of(ano, mes, dia));
            }
            if (limpo.length() == 6) {
                int dia = Integer.parseInt(limpo.substring(0, 2));
                int mes = Integer.parseInt(limpo.substring(2, 4));
                int ano = 2000 + Integer.parseInt(limpo.substring(4, 6));
                return Optional.of(LocalDate.of(ano, mes, dia));
            }
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    private Optional<LocalDate> parseComBarras(String limpo) {
        String[] partes = limpo.split("/", -1);
        if (partes.length != 2 && partes.length != 3) {
            return Optional.empty();
        }
        for (String parte : partes) {
            if (parte.isEmpty() || parte.length() > 4
                    || !parte.chars().allMatch(Character::isDigit)) {
                return Optional.empty();
            }
        }
        int dia = Integer.parseInt(partes[0]);
        int mes = Integer.parseInt(partes[1]);
        int ano;
        if (partes.length == 2) {
            ano = Year.now().getValue();
        } else if (partes[2].length() == 2) {
            ano = 2000 + Integer.parseInt(partes[2]);
        } else if (partes[2].length() == 4) {
            ano = Integer.parseInt(partes[2]);
        } else {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.of(ano, mes, dia));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * Máscara ao vivo: insere {@code /} após dia e mês. Retorna {@code null}
     * para rejeitar a digitação (letra ou dígito além de 8).
     */
    public static String mascarar(String bruto) {
        if (bruto == null) {
            return "";
        }
        StringBuilder digitos = new StringBuilder();
        for (int i = 0; i < bruto.length(); i++) {
            char c = bruto.charAt(i);
            if (Character.isDigit(c)) {
                digitos.append(c);
            } else if (c != '/' && !Character.isWhitespace(c)) {
                return null;
            }
        }
        if (digitos.length() > 8) {
            return null;
        }
        String d = digitos.toString();
        StringBuilder resultado = new StringBuilder(d.substring(0, Math.min(2, d.length())));
        if (d.length() > 2) {
            resultado.append('/').append(d.substring(2, Math.min(4, d.length())));
        }
        if (d.length() > 4) {
            resultado.append('/').append(d.substring(4));
        }
        return resultado.toString();
    }

    /** Resultado de inserir/apagar: texto mascarado e quantos dígitos ficam antes do caret. */
    public record ResultadoInsercao(String texto, int digitosAntesDoCaret) {
    }

    /**
     * Insere dígitos (de digitação ou colagem) sobre a seleção atual e remascara.
     * Sem seleção e data completa (8 dígitos), um dígito sobrescreve o do caret.
     * Retorna {@code null} se passar de 8 dígitos.
     */
    public static ResultadoInsercao inserir(String textoAtual, int inicioSelecao, int fimSelecao,
                                            String digitosInseridos) {
        String novos = somenteDigitos(digitosInseridos);
        if (novos.isEmpty()) {
            return null;
        }
        String antes = somenteDigitos(textoAtual.substring(0, inicioSelecao));
        String depois = somenteDigitos(textoAtual.substring(fimSelecao));
        boolean semSelecao = inicioSelecao == fimSelecao;
        if (semSelecao && novos.length() == 1 && antes.length() + depois.length() == 8
                && antes.length() < 8) {
            depois = depois.substring(1);
        }
        if (antes.length() + novos.length() + depois.length() > 8) {
            return null;
        }
        String combinado = antes + novos + depois;
        return new ResultadoInsercao(mascarar(combinado), antes.length() + novos.length());
    }

    /**
     * Apaga a seleção ou o dígito antes/depois do caret e remascara.
     * Retorna {@code null} quando não há o que apagar.
     */
    public static ResultadoInsercao apagar(String textoAtual, int inicioSelecao, int fimSelecao,
                                           boolean paraTras) {
        String antes = somenteDigitos(textoAtual.substring(0, inicioSelecao));
        String depois = somenteDigitos(textoAtual.substring(fimSelecao));
        String combinado;
        int digitosAntesDoCaret;
        if (inicioSelecao != fimSelecao) {
            combinado = antes + depois;
            digitosAntesDoCaret = antes.length();
        } else if (paraTras) {
            if (antes.isEmpty()) {
                return null;
            }
            combinado = antes.substring(0, antes.length() - 1) + depois;
            digitosAntesDoCaret = antes.length() - 1;
        } else {
            if (depois.isEmpty()) {
                return null;
            }
            combinado = antes + depois.substring(1);
            digitosAntesDoCaret = antes.length();
        }
        return new ResultadoInsercao(mascarar(combinado), digitosAntesDoCaret);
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

    /** Caret após recompor a máscara: conta apenas dígitos. */
    public static int posicaoAposDigitos(String texto, int quantidadeDigitos) {
        if (quantidadeDigitos <= 0) {
            return 0;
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
}
