package com.exemplo.financeiro.service;

import com.exemplo.financeiro.model.Lancamento;
import com.exemplo.financeiro.repository.LancamentoRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanilhaServiceTest {

    private static final LocalDate DATA = LocalDate.of(2026, 1, 15);

    private final RepositorioFalso repositorio = new RepositorioFalso();
    private final PlanilhaService service = new PlanilhaService(repositorio);

    @Test
    void construtorRejeitaRepositorioNulo() {
        NullPointerException erro = assertThrows(NullPointerException.class,
                () -> new PlanilhaService(null));
        assertEquals("repositorio", erro.getMessage());
    }

    @Test
    void carregarLancamentosRetornaDadosDoRepositorioSemSalvar() {
        Lancamento salario = linha(DATA, "Salário", "3000.00");
        repositorio.dados.add(salario);

        List<Lancamento> resultado = service.carregarLancamentos();

        assertEquals(List.of(salario), resultado);
        assertEquals(0, repositorio.salvamentos.size());
    }

    @Test
    void carregarLancamentosCriaSaldoInicialQuandoRepositorioVazio() {
        LocalDate antes = LocalDate.now();

        List<Lancamento> resultado = service.carregarLancamentos();

        LocalDate depois = LocalDate.now();
        assertEquals(1, resultado.size());
        Lancamento saldoInicial = resultado.get(0);
        assertEquals("Saldo inicial", saldoInicial.getDescricao());
        assertEquals(new BigDecimal("0.00"), saldoInicial.getValor());
        assertFalse(saldoInicial.getData().isBefore(antes));
        assertFalse(saldoInicial.getData().isAfter(depois));
        assertEquals(1, repositorio.salvamentos.size());
        assertEquals(resultado, repositorio.salvamentos.get(0));
        assertSame(saldoInicial, repositorio.salvamentos.get(0).get(0));
    }

    @Test
    void carregarLancamentosLeRepositorioACadaChamada() {
        Lancamento primeiro = linha(DATA, "Primeiro", "10.00");
        repositorio.dados.add(primeiro);

        List<Lancamento> primeiraLeitura = service.carregarLancamentos();
        Lancamento segundo = linha(DATA, "Segundo", "20.00");
        repositorio.dados.add(segundo);
        List<Lancamento> segundaLeitura = service.carregarLancamentos();

        assertEquals(List.of(primeiro), primeiraLeitura);
        assertEquals(List.of(primeiro, segundo), segundaLeitura);
        assertEquals(0, repositorio.salvamentos.size());
    }

    @Test
    void adicionarIncluiLinhaSalvaERetornaMesmaInstancia() {
        List<Lancamento> lista = new ArrayList<>();

        Lancamento retorno = service.adicionar(lista, DATA, "Mercado", new BigDecimal("123.45"));

        assertEquals(1, lista.size());
        assertSame(retorno, lista.get(0));
        assertEquals(DATA, retorno.getData());
        assertEquals("Mercado", retorno.getDescricao());
        assertEquals(new BigDecimal("123.45"), retorno.getValor());
        assertEquals(1, repositorio.salvamentos.size());
        assertEquals(lista, repositorio.salvamentos.get(0));
        assertSame(retorno, repositorio.salvamentos.get(0).get(0));
    }

    @Test
    void adicionarAceitaDataNulaECriaLinhaEmBranco() {
        List<Lancamento> lista = new ArrayList<>();

        Lancamento retorno = service.adicionar(lista, null, "", BigDecimal.ZERO);

        assertEquals(1, lista.size());
        assertNull(retorno.getData());
        assertEquals("", retorno.getDescricao());
        assertEquals(new BigDecimal("0.00"), retorno.getValor());
        assertEquals(1, repositorio.salvamentos.size());
    }

    @Test
    void adicionarRejeitaListaNula() {
        NullPointerException erro = assertThrows(NullPointerException.class,
                () -> service.adicionar(null, DATA, "Mercado", new BigDecimal("10.00")));
        assertEquals("lancamentos", erro.getMessage());
        assertTrue(repositorio.salvamentos.isEmpty());
    }

    @Test
    void removerLinhaPresenteRemoveESalva() {
        Lancamento linha = linha(DATA, "Mercado", "50.00");
        List<Lancamento> lista = new ArrayList<>(List.of(linha));

        service.remover(lista, linha);

        assertTrue(lista.isEmpty());
        assertEquals(1, repositorio.salvamentos.size());
        assertTrue(repositorio.salvamentos.get(0).isEmpty());
    }

    @Test
    void removerNaoAlteraNemSalvaQuandoListaOuLinhaNula() {
        Lancamento linha = linha(DATA, "Mercado", "50.00");
        List<Lancamento> lista = new ArrayList<>(List.of(linha));

        assertDoesNotThrow(() -> service.remover(null, linha));
        assertDoesNotThrow(() -> service.remover(lista, null));

        assertEquals(List.of(linha), lista);
        assertTrue(repositorio.salvamentos.isEmpty());
    }

    @Test
    void removerNaoAlteraNemSalvaQuandoLinhaAusente() {
        Lancamento presente = linha(DATA, "Mercado", "50.00");
        Lancamento ausente = linha(DATA, "Farmácia", "20.00");
        List<Lancamento> lista = new ArrayList<>(List.of(presente));

        service.remover(lista, ausente);

        assertEquals(List.of(presente), lista);
        assertTrue(repositorio.salvamentos.isEmpty());
    }

    @Test
    void atualizarAlteraCamposDaLinhaESalva() {
        Lancamento linha = linha(DATA, "Mercado", "50.00");
        List<Lancamento> lista = new ArrayList<>(List.of(linha));
        LocalDate novaData = LocalDate.of(2026, 2, 1);

        service.atualizar(lista, linha, novaData, "Feira", new BigDecimal("75.90"));

        assertEquals(novaData, linha.getData());
        assertEquals("Feira", linha.getDescricao());
        assertEquals(new BigDecimal("75.90"), linha.getValor());
        assertEquals(1, repositorio.salvamentos.size());
        assertEquals(lista, repositorio.salvamentos.get(0));
    }

    @Test
    void atualizarNaoAlteraNemSalvaQuandoListaNulaOuLinhaAusente() {
        Lancamento presente = linha(DATA, "Mercado", "50.00");
        Lancamento ausente = linha(DATA, "Farmácia", "20.00");
        List<Lancamento> lista = new ArrayList<>(List.of(presente));

        assertDoesNotThrow(() -> service.atualizar(null, ausente, DATA, "Outro", new BigDecimal("1.00")));
        assertDoesNotThrow(() -> service.atualizar(lista, ausente, DATA, "Outro", new BigDecimal("1.00")));

        assertEquals("Mercado", presente.getDescricao());
        assertEquals(new BigDecimal("50.00"), presente.getValor());
        assertTrue(repositorio.salvamentos.isEmpty());
    }

    @Test
    void atualizarRejeitaLinhaNula() {
        NullPointerException erro = assertThrows(NullPointerException.class,
                () -> service.atualizar(new ArrayList<>(), null, DATA, "Mercado", new BigDecimal("10.00")));
        assertEquals("linha", erro.getMessage());
        assertTrue(repositorio.salvamentos.isEmpty());
    }

    @Test
    void calcularTotaisDeColecaoVaziaRetornaZeros() {
        Totais totais = service.calcularTotais(List.of());

        assertEquals(new BigDecimal("0.00"), totais.totalEntradas());
        assertEquals(new BigDecimal("0.00"), totais.totalSaidas());
        assertEquals(new BigDecimal("0.00"), totais.saldoFinal());
    }

    @Test
    void calcularTotaisSomaEntradasSaidasRetornaSaidasPositivasESaldo() {
        List<Lancamento> lancamentos = List.of(
                linha(DATA, "Salário", "100.00"),
                linha(DATA, "Mercado", "-40.00"),
                linha(DATA, "Ajuste", "0.00"),
                linha(DATA, "Freela", "25.50"),
                linha(DATA, "Transporte", "-10.25"));

        Totais totais = service.calcularTotais(lancamentos);

        assertEquals(new BigDecimal("125.50"), totais.totalEntradas());
        assertEquals(new BigDecimal("50.25"), totais.totalSaidas());
        assertEquals(new BigDecimal("75.25"), totais.saldoFinal());
    }

    @Test
    void calcularTotaisArredondaValoresParaDuasCasas() {
        Lancamento entrada = new Lancamento(DATA, "Entrada", BigDecimal.ZERO) {
            @Override
            public BigDecimal getValor() {
                return new BigDecimal("10.005");
            }
        };
        Lancamento saida = new Lancamento(DATA, "Saída", BigDecimal.ZERO) {
            @Override
            public BigDecimal getValor() {
                return new BigDecimal("-0.005");
            }
        };

        Totais totais = service.calcularTotais(List.of(entrada, saida));

        assertEquals(new BigDecimal("10.01"), totais.totalEntradas());
        assertEquals(new BigDecimal("0.01"), totais.totalSaidas());
        assertEquals(new BigDecimal("10.00"), totais.saldoFinal());
    }

    @Test
    void calcularTotaisRejeitaColecaoNula() {
        NullPointerException erro = assertThrows(NullPointerException.class,
                () -> service.calcularTotais(null));
        assertEquals("lancamentos", erro.getMessage());
    }

    @Test
    void salvarRejeitaListaNula() {
        NullPointerException erro = assertThrows(NullPointerException.class,
                () -> service.salvar(null));
        assertEquals("lancamentos", erro.getMessage());
        assertTrue(repositorio.salvamentos.isEmpty());
    }

    @Test
    void salvarEnviaCopiaImutavelIndependenteDaListaOriginal() {
        Lancamento primeiro = linha(DATA, "Primeiro", "10.00");
        Lancamento segundo = linha(DATA, "Segundo", "20.00");
        List<Lancamento> lista = new ArrayList<>(List.of(primeiro));

        service.salvar(lista);

        List<Lancamento> salvo = repositorio.salvamentos.get(0);
        assertEquals(List.of(primeiro), salvo);
        assertThrows(UnsupportedOperationException.class, () -> salvo.add(segundo));
        lista.add(segundo);
        assertEquals(List.of(primeiro), salvo);
    }

    private static Lancamento linha(LocalDate data, String descricao, String valor) {
        return new Lancamento(data, descricao, new BigDecimal(valor));
    }

    private static class RepositorioFalso implements LancamentoRepository {

        private final List<Lancamento> dados = new ArrayList<>();
        private final List<List<Lancamento>> salvamentos = new ArrayList<>();

        @Override
        public List<Lancamento> carregarTodos() {
            return dados;
        }

        @Override
        public void salvarTodos(List<Lancamento> lancamentos) {
            salvamentos.add(lancamentos);
            dados.clear();
            dados.addAll(lancamentos);
        }
    }
}
