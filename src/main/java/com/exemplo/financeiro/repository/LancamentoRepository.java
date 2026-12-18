package com.exemplo.financeiro.repository;

import com.exemplo.financeiro.model.Lancamento;

import java.util.List;

/**
 * Porta de persistência dos lançamentos. A implementação concreta
 * (SQLite, memória) é responsabilidade da infraestrutura.
 */
public interface LancamentoRepository {

    List<Lancamento> carregarTodos();

    void salvarTodos(List<Lancamento> lancamentos);
}
