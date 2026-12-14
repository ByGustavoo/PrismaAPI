package br.com.prismaapi.service.limitegasto;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.FormaLancamento;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.lancamento.LancamentoRequestDTO;
import br.com.prismaapi.model.entity.compraparcelada.CompraParcelada;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.categoria.CategoriaRepository;
import br.com.prismaapi.repository.compraparcelada.CompraParceladaRepository;
import br.com.prismaapi.service.lancamento.LancamentoService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@SpringBootTest
class GastosDoMesServiceTest extends AbstractTest {

    @Autowired
    private CartaoRepository cartaoRepository;

    @Autowired
    private LancamentoService lancamentoService;

    @Autowired
    private GastosDoMesService gastosDoMesService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private CompraParceladaRepository compraParceladaRepository;

    @Test
    void calcularTest() {
        var gastos = Assertions.assertDoesNotThrow(() -> gastosDoMesService.calcular(LocalDate.now()));
        Assertions.assertTrue(gastos.renda().signum() > 0);
        Assertions.assertTrue(gastos.costume().signum() > 0);
    }

    @Test
    void calcularSemHistoricoTest() {
        var gastos = gastosDoMesService.calcular(LocalDate.of(1990, 1, 15));

        Assertions.assertNull(gastos.costume());
        Assertions.assertEquals(new BigDecimal("0.00"), gastos.feito());
    }

    @Test
    void calcularComCompraNoCreditoTest() {
        var valor = new BigDecimal("300.00");
        var antes = gastosDoMesService.calcular(LocalDate.now()).feito();

        salvarCompraNoCredito(valor);

        Assertions.assertEquals(antes.add(valor), gastosDoMesService.calcular(LocalDate.now()).feito());
    }

    @Test
    void calcularComCompraParceladaTest() {
        var hoje = LocalDate.now();
        var compra = new CompraParcelada();
        var antes = gastosDoMesService.calcular(hoje);
        var antesNoProximoMes = gastosDoMesService.calcular(hoje.plusMonths(1).withDayOfMonth(1));

        compra.setDescricao("Geladeira");
        compra.setValorTotal(new BigDecimal("900.00"));
        compra.setParcelas((short) 2);
        compra.setDataCompra(hoje);
        compra.setPrimeiroMes(YearMonth.from(hoje).plusMonths(1).atDay(1));
        compra.setCartao(cartaoRepository.getReferenceById(idCartao()));
        compraParceladaRepository.saveAndFlush(compra);

        Assertions.assertEquals(antes.feito().add(new BigDecimal("450.00")), gastosDoMesService.calcular(hoje).feito());
        Assertions.assertEquals(antesNoProximoMes.feito().add(new BigDecimal("450.00")), gastosDoMesService.calcular(hoje.plusMonths(1).withDayOfMonth(1)).feito());
    }

    private void salvarCompraNoCredito(BigDecimal valor) {
        lancamentoService.salvar(new LancamentoRequestDTO(
                "Despesa fora do comum",
                valor,
                TipoLancamento.DESPESA,
                SituacaoLancamento.PAGO,
                FormaLancamento.CARTAO_CREDITO,
                LocalDate.now(),
                buscar(categoriaRepository, categoria -> categoria.getNome().equals("Compras")).getId(),
                idCartao(),
                null,
                null,
                null));
    }

    private UUID idCartao() {
        return buscar(cartaoRepository, cartao -> cartao.getNome().equals("Aurora Platinum")).getId();
    }
}