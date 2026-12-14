package br.com.prismaapi.service.previsao;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.model.dto.previsao.GastoVariavelDoCartao;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.util.ValorUtil;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@SpringBootTest
class PrevisaoCartaoServiceTest extends AbstractTest {

    @Autowired
    private FaturaService faturaService;

    @Autowired
    private CartaoRepository cartaoRepository;

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private PrevisaoCartaoService previsaoCartaoService;

    @Test
    void noCreditoTest() {
        Assertions.assertTrue(previsaoCartaoService.noCredito(buscar(cartaoRepository, cartao -> cartao.getNome().equals("Aurora Platinum"))));
        Assertions.assertFalse(previsaoCartaoService.noCredito(null));
    }

    @Test
    void compraNoCreditoTest() {
        Assertions.assertTrue(previsaoCartaoService.compraNoCredito(compraDoAurora()));
    }

    @Test
    void variaveisPorCartaoTest() {
        var limite = new BigDecimal("500.00");
        var inicio = YearMonth.now().minusMonths(3).atDay(1);
        var despesas = lancamentoRepository.buscarComOrigemEntre(inicio, YearMonth.now().atDay(1).minusDays(1));

        var gastos = Assertions.assertDoesNotThrow(() -> previsaoCartaoService.variaveisPorCartao(despesas, Map.of(), limite, 3));
        Assertions.assertNotNull(gastos);
        Assertions.assertTrue(ValorUtil.somarEmReais(gastos.stream().map(GastoVariavelDoCartao::mensal)).compareTo(limite) <= 0);
    }

    @Test
    void comprasPorVencimentoTest() {
        var hoje = LocalDate.now();
        var compra = compraDoAurora();
        var vencimento = faturaService.vencimentoDaCompra(compra.getCartao(), compra.getData());

        var compras = Assertions.assertDoesNotThrow(() -> previsaoCartaoService.comprasPorVencimento(List.of(compra), List.of(), hoje, hoje.plusMonths(2)));
        Assertions.assertNotNull(compras);
        Assertions.assertEquals(0, compra.getValor().compareTo(compras.get(vencimento)));
    }

    private Lancamento compraDoAurora() {
        return lancamentoRepository.buscarComOrigemEntre(LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(1))
                .stream()
                .filter(lancamento -> lancamento.getCartao() != null && lancamento.getCartao().getNome().equals("Aurora Platinum"))
                .filter(lancamento -> lancamento.getDataPagamentoFatura() == null)
                .filter(lancamento -> !faturaService.vencimentoDaCompra(lancamento.getCartao(), lancamento.getData()).isBefore(LocalDate.now()))
                .findFirst()
                .orElseThrow();
    }
}