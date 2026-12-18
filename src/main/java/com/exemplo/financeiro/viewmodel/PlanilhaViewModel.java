package com.exemplo.financeiro.viewmodel;

import com.exemplo.financeiro.formaters.FormatadorMoeda;
import com.exemplo.financeiro.model.Lancamento;
import com.exemplo.financeiro.service.PlanilhaService;
import com.exemplo.financeiro.viewmodel.vo.LancamentoVO;
import com.exemplo.financeiro.viewmodel.vo.TotaisVO;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Estado da tela da planilha: linhas {@link LancamentoVO} editáveis e
 * {@link TotaisVO} observável. Carregamento é dinâmico: acontece em
 * {@link #carregar()}, chamado pelo controller no ciclo de vida da tela.
 * Traduz edições da view para o serviço usando a lista atual de domínios,
 * guardada em mapa por identidade VO ↔ {@link Lancamento}.
 */
public class PlanilhaViewModel {

    private final PlanilhaService servico;
    private final FormatadorMoeda formatadorMoeda = new FormatadorMoeda();

    private final ObservableList<LancamentoVO> linhas = FXCollections.observableArrayList();
    private final Map<LancamentoVO, Lancamento> dominios = new IdentityHashMap<>();
    private final TotaisVO totais = TotaisVO.vazio();

    public PlanilhaViewModel(PlanilhaService servico) {
        this.servico = Objects.requireNonNull(servico, "servico");
    }

    /** Carrega lançamentos do service neste momento e repovoa a tela. */
    public void carregar() {
        linhas.clear();
        dominios.clear();
        for (Lancamento lancamento : servico.carregarLancamentos()) {
            linhas.add(criarLinha(lancamento));
        }
        recalcularTotais();
    }

    public ObservableList<LancamentoVO> getLinhas() {
        return linhas;
    }

    public TotaisVO getTotais() {
        return totais;
    }

    public LancamentoVO adicionarLinha() {
        Lancamento lancamento = servico.adicionar(
                lancamentosAtuais(), null, "", BigDecimal.ZERO);
        LancamentoVO linha = criarLinha(lancamento);
        linhas.add(linha);
        recalcularTotais();
        return linha;
    }

    public void remover(LancamentoVO linha) {
        if (linha == null) {
            return;
        }
        Lancamento lancamento = dominios.get(linha);
        if (lancamento != null) {
            servico.remover(lancamentosAtuais(), lancamento);
        }
        dominios.remove(linha);
        linhas.remove(linha);
        recalcularTotais();
    }

    private LancamentoVO criarLinha(Lancamento lancamento) {
        LancamentoVO linha = LancamentoVO.from(lancamento);
        dominios.put(linha, lancamento);
        linha.data().addListener((obs, antigo, novo) -> aoAlterarLinha(linha));
        linha.descricao().addListener((obs, antigo, novo) -> aoAlterarLinha(linha));
        linha.valor().addListener((obs, antigo, novo) -> aoAlterarLinha(linha));
        return linha;
    }

    private void aoAlterarLinha(LancamentoVO linha) {
        Lancamento lancamento = dominios.get(linha);
        if (lancamento == null) {
            return;
        }
        servico.atualizar(lancamentosAtuais(), lancamento,
                linha.getData(), linha.getDescricao(), linha.getValor());
        // O serviço normaliza o domínio; refletir valores normalizados na view.
        // Cada setter dispara este listener só quando o valor realmente muda,
        // então a segunda passagem termina sem nova alteração.
        if (!Objects.equals(linha.getData(), lancamento.getData())) {
            linha.setData(lancamento.getData());
        }
        if (!Objects.equals(linha.getDescricao(), lancamento.getDescricao())) {
            linha.setDescricao(lancamento.getDescricao());
        }
        if (!Objects.equals(linha.getValor(), lancamento.getValor())) {
            linha.setValor(lancamento.getValor());
        }
        recalcularTotais();
    }

    private List<Lancamento> lancamentosAtuais() {
        List<Lancamento> atuais = new ArrayList<>(linhas.size());
        for (LancamentoVO linha : linhas) {
            Lancamento lancamento = dominios.get(linha);
            if (lancamento != null) {
                atuais.add(lancamento);
            }
        }
        return atuais;
    }

    private void recalcularTotais() {
        totais.atualizar(servico.calcularTotais(lancamentosAtuais()), formatadorMoeda);
    }
}
