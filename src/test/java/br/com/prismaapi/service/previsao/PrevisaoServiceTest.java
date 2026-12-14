package br.com.prismaapi.service.previsao;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.FormaLancamento;
import br.com.prismaapi.enums.Frequencia;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.SituacaoRecorrente;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.model.dto.lancamento.LancamentoRequestDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrenteRequestDTO;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.categoria.CategoriaRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.service.lancamento.LancamentoService;
import br.com.prismaapi.service.recorrente.RecorrenteService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

@SpringBootTest
class PrevisaoServiceTest extends AbstractTest {

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private PrevisaoService previsaoService;

    @Autowired
    private CartaoRepository cartaoRepository;

    @Autowired
    private LancamentoService lancamentoService;

    @Autowired
    private RecorrenteService recorrenteService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void preverTest() {
        var previsao = Assertions.assertDoesNotThrow(() -> previsaoService.prever(6));
        Assertions.assertNotNull(previsao);
    }

    @Test
    void preverComCompraNoCartaoTest() {
        var valor = new BigDecimal("777.00");
        var idCategoria = buscar(categoriaRepository, categoria -> categoria.getNome().equals("Compras")).getId();
        var idCartao = buscar(cartaoRepository, cartao -> cartao.getNome().equals("Aurora Platinum")).getId();

        var saldoAntes = previsaoService.prever(3).saldoFinal();

        lancamentoService.salvar(new LancamentoRequestDTO(
                "Compra fora do comum",
                valor,
                TipoLancamento.DESPESA,
                SituacaoLancamento.PAGO,
                FormaLancamento.CARTAO_CREDITO,
                LocalDate.now(),
                idCategoria,
                idCartao,
                null,
                null,
                null));

        Assertions.assertEquals(saldoAntes.subtract(valor), previsaoService.prever(3).saldoFinal());
    }

    @Test
    void preverComReceitaRecorrenteTest() {
        var valor = new BigDecimal("500.00");
        var amanha = LocalDate.now().plusDays(1);
        var idCategoria = buscar(categoriaRepository, categoria -> categoria.getNome().equals("Salário")).getId();
        var idConta = buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId();

        var receitaAntes = previsaoService.prever(3).restanteMesAtual().receita();

        recorrenteService.salvar(new RecorrenteRequestDTO(
                TipoRecorrente.RECEITA,
                "Adiantamento",
                valor,
                idCategoria,
                Frequencia.ANUAL,
                amanha,
                idConta,
                SituacaoRecorrente.ATIVO,
                false,
                null));

        var esperada = YearMonth.from(amanha).equals(YearMonth.now()) ? receitaAntes.add(valor) : receitaAntes;

        Assertions.assertEquals(esperada, previsaoService.prever(3).restanteMesAtual().receita());
    }
}