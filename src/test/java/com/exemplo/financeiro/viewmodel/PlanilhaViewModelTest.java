package com.exemplo.financeiro.viewmodel;

import com.exemplo.financeiro.model.Lancamento;
import com.exemplo.financeiro.repository.LancamentoRepository;
import com.exemplo.financeiro.service.PlanilhaService;
import com.exemplo.financeiro.viewmodel.vo.LancamentoVO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlanilhaViewModelTest {

    @Test
    void adicionarLinhaCriaDataVaziaDescricaoVaziaEValorZero() {
        List<Lancamento> dados = new ArrayList<>();
        LancamentoRepository repositorio = new LancamentoRepository() {
            @Override
            public List<Lancamento> carregarTodos() {
                return dados;
            }

            @Override
            public void salvarTodos(List<Lancamento> lancamentos) {
                dados.clear();
                dados.addAll(lancamentos);
            }
        };
        PlanilhaViewModel viewModel = new PlanilhaViewModel(new PlanilhaService(repositorio));

        LancamentoVO linha = viewModel.adicionarLinha();

        assertNull(linha.getData());
        assertEquals("", linha.getDescricao());
        assertEquals(new BigDecimal("0.00"), linha.getValor());
        assertEquals(1, viewModel.getLinhas().size());
        assertEquals(1, dados.size());
        assertNull(dados.get(0).getData());
    }
}
