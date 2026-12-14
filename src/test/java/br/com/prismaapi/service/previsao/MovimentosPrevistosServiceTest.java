package br.com.prismaapi.service.previsao;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.recorrente.RecorrentesLancadas;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@SpringBootTest
class MovimentosPrevistosServiceTest extends AbstractTest {

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private CartaoRepository cartaoRepository;

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private RecorrenteRepository recorrenteRepository;

    @Autowired
    private MovimentosPrevistosService movimentosPrevistosService;

    @Test
    void emAbertoNoMesTest() {
        var emAberto = Assertions.assertDoesNotThrow(() -> movimentosPrevistosService.emAbertoNoMes(YearMonth.now()));
        Assertions.assertNotNull(emAberto);
    }

    @Test
    void despesasDoTotalTest() {
        var despesas = Assertions.assertDoesNotThrow(() -> movimentosPrevistosService.despesasDoTotal(recorrenteRepository.buscarComOrigemECategoria()));
        Assertions.assertTrue(despesas.stream().anyMatch(despesa -> despesa.getDescricao().equals("Aluguel")));
        Assertions.assertTrue(despesas.stream().noneMatch(despesa -> despesa.getDescricao().equals("Salário mensal")));
    }

    @Test
    void receitasDoTotalTest() {
        var receitas = Assertions.assertDoesNotThrow(() -> movimentosPrevistosService.receitasDoTotal(recorrenteRepository.buscarComOrigemECategoria()));
        Assertions.assertTrue(receitas.stream().anyMatch(receita -> receita.getDescricao().equals("Salário mensal")));
        Assertions.assertTrue(receitas.stream().noneMatch(receita -> receita.getDescricao().equals("Aluguel")));
    }

    @Test
    void aLancarTest() {
        var inicio = YearMonth.now().plusMonths(1).atDay(1);
        var aluguel = buscar(recorrenteRepository, recorrente -> recorrente.getDescricao().equals("Aluguel"));
        var lancadas = RecorrentesLancadas.de(TipoLancamento.DESPESA, List.of());

        Assertions.assertEquals(1, movimentosPrevistosService.aLancar(aluguel, lancadas, inicio, YearMonth.from(inicio).atEndOfMonth()).size());
    }

    @Test
    void pagoPeloTotalTest() {
        Assertions.assertTrue(movimentosPrevistosService.pagoPeloTotal(buscar(cartaoRepository, cartao -> cartao.getNome().equals("Aurora Platinum"))));
    }

    @Test
    void receitasAReceberTest() {
        var salario = recorrenteRepository.buscarComOrigemECategoria()
                .stream()
                .filter(recorrente -> recorrente.getDescricao().equals("Salário mensal"))
                .toList();

        var inicio = YearMonth.now().plusMonths(1).atDay(1);
        var aReceber = movimentosPrevistosService.receitasAReceber(salario, List.of(), inicio, YearMonth.from(inicio).atEndOfMonth());

        Assertions.assertEquals(0, salario.getFirst().getValor().compareTo(aReceber));
    }

    @Test
    void despesasALancarTest() {
        var aluguel = recorrenteRepository.buscarComOrigemECategoria()
                .stream()
                .filter(recorrente -> recorrente.getDescricao().equals("Aluguel"))
                .toList();

        var inicio = YearMonth.now().plusMonths(1).atDay(1);
        var aLancar = movimentosPrevistosService.despesasALancar(aluguel, List.of(), inicio, YearMonth.from(inicio).atEndOfMonth());

        Assertions.assertEquals(0, aluguel.getFirst().getValor().compareTo(aLancar));
    }

    @Test
    void despesasPorSaidaTest() {
        var aluguel = recorrenteRepository.buscarComOrigemECategoria()
                .stream()
                .filter(recorrente -> recorrente.getDescricao().equals("Aluguel"))
                .toList();

        var inicio = YearMonth.now().plusMonths(1).atDay(1);
        var saidas = movimentosPrevistosService.despesasPorSaida(aluguel, List.of(), inicio, YearMonth.from(inicio).atEndOfMonth());

        Assertions.assertEquals(1, saidas.size());
        Assertions.assertEquals(0, aluguel.getFirst().getValor().compareTo(saidas.firstEntry().getValue()));
    }

    @Test
    void receitaDoTotalTest() {
        Assertions.assertTrue(movimentosPrevistosService.receitaDoTotal(lancamento(TipoLancamento.RECEITA)));
        Assertions.assertFalse(movimentosPrevistosService.receitaDoTotal(lancamento(TipoLancamento.DESPESA)));
    }

    @Test
    void despesaDoTotalTest() {
        Assertions.assertTrue(movimentosPrevistosService.despesaDoTotal(lancamento(TipoLancamento.DESPESA)));
        Assertions.assertFalse(movimentosPrevistosService.despesaDoTotal(lancamento(TipoLancamento.RECEITA)));
    }

    @Test
    void aporteTest() {
        var transferencia = lancamento(TipoLancamento.TRANSFERENCIA);

        Assertions.assertTrue(movimentosPrevistosService.aporte(transferencia));

        transferencia.setContaDestino(buscar(contaRepository, conta -> conta.getNome().equals("Carteira")));

        Assertions.assertFalse(movimentosPrevistosService.aporte(transferencia));
    }

    @Test
    void pesaNoTotalTest() {
        Assertions.assertFalse(movimentosPrevistosService.pesaNoTotal(null));
        Assertions.assertTrue(movimentosPrevistosService.pesaNoTotal(buscar(contaRepository, conta -> conta.getNome().equals("Conta principal"))));
    }

    private Lancamento lancamento(TipoLancamento tipo) {
        var lancamento = new Lancamento();

        lancamento.setTipo(tipo);
        lancamento.setData(LocalDate.now());
        lancamento.setValor(BigDecimal.TEN);
        lancamento.setConta(buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")));

        return lancamento;
    }
}