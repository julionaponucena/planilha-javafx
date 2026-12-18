package com.exemplo.financeiro.service;

import com.exemplo.financeiro.model.Lancamento;
import com.exemplo.financeiro.repository.LancamentoRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Regras da planilha única, sem estado próprio. Único componente:
 * {@link LancamentoRepository} injetado. Carregamento é dinâmico:
 * {@link #carregarLancamentos()} lê do repository a cada chamada.
 * Quem mantém a lista em memória é o chamador (ViewModel).
 * Não conhece JavaFX nem arquivos.
 */
public class PlanilhaService {

    private final LancamentoRepository repositorio;

    public PlanilhaService(LancamentoRepository repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio");
    }

    /**
     * Carrega lançamentos do repository neste momento. Lista vazia ganha
     * a linha {@code Saldo inicial}, persistida em seguida.
     */
    public List<Lancamento> carregarLancamentos() {
        List<Lancamento> lancamentos = new ArrayList<>(repositorio.carregarTodos());
        if (lancamentos.isEmpty()) {
            lancamentos.add(new Lancamento(LocalDate.now(), "Saldo inicial", BigDecimal.ZERO));
            salvar(lancamentos);
        }
        return lancamentos;
    }

    public Lancamento adicionar(List<Lancamento> lancamentos,
                                 LocalDate data, String descricao, BigDecimal valor) {
        Objects.requireNonNull(lancamentos, "lancamentos");
        Lancamento linha = new Lancamento(data, descricao, valor);
        lancamentos.add(linha);
        salvar(lancamentos);
        return linha;
    }

    public void remover(List<Lancamento> lancamentos, Lancamento linha) {
        if (lancamentos != null && linha != null && lancamentos.remove(linha)) {
            salvar(lancamentos);
        }
    }

    public void atualizar(List<Lancamento> lancamentos, Lancamento linha,
                          LocalDate data, String descricao, BigDecimal valor) {
        Objects.requireNonNull(linha, "linha");
        if (lancamentos == null || !lancamentos.contains(linha)) {
            return;
        }
        linha.setData(data);
        linha.setDescricao(descricao);
        linha.setValor(valor);
        salvar(lancamentos);
    }

    /** Calcula entradas, saídas e saldo final dos lançamentos recebidos. */
    public Totais calcularTotais(Collection<Lancamento> lancamentos) {
        Objects.requireNonNull(lancamentos, "lancamentos");
        BigDecimal saldo = BigDecimal.ZERO;
        BigDecimal entradas = BigDecimal.ZERO;
        BigDecimal saidas = BigDecimal.ZERO;

        for (Lancamento linha : lancamentos) {
            BigDecimal valor = linha.getValor() == null ? BigDecimal.ZERO : linha.getValor();
            if (valor.compareTo(BigDecimal.ZERO) > 0) {
                entradas = entradas.add(valor);
            } else if (valor.compareTo(BigDecimal.ZERO) < 0) {
                saidas = saidas.subtract(valor);
            }
            saldo = saldo.add(valor);
        }

        return new Totais(entradas, saidas, saldo);
    }

    public void salvar(List<Lancamento> lancamentos) {
        repositorio.salvarTodos(List.copyOf(Objects.requireNonNull(lancamentos, "lancamentos")));
    }
}
