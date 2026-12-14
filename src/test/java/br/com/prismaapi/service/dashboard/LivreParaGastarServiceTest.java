package br.com.prismaapi.service.dashboard;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.FormaLancamento;
import br.com.prismaapi.enums.Frequencia;
import br.com.prismaapi.enums.RegraDoLimite;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.SituacaoRecorrente;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.model.dto.lancamento.LancamentoRequestDTO;
import br.com.prismaapi.model.dto.limitegasto.LimiteGastoRequestDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrenteRequestDTO;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.categoria.CategoriaRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.service.lancamento.LancamentoService;
import br.com.prismaapi.service.limitegasto.LimiteGastoService;
import br.com.prismaapi.service.recorrente.RecorrenteService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@SpringBootTest
class LivreParaGastarServiceTest extends AbstractTest {

    @Autowired
    private FaturaService faturaService;

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private CartaoRepository cartaoRepository;

    @Autowired
    private LancamentoService lancamentoService;

    @Autowired
    private RecorrenteService recorrenteService;

    @Autowired
    private LimiteGastoService limiteGastoService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private LivreParaGastarService livreParaGastarService;

    @Test
    void calcularTest() {
        var livre = Assertions.assertDoesNotThrow(() -> livreParaGastarService.calcular(new BigDecimal("500000.00"), LocalDate.now()));

        Assertions.assertNotEquals(RegraDoLimite.SALDO, livre.regra());
        Assertions.assertEquals(livre.limite().subtract(livre.gastoFeito()).subtract(livre.gastoPrevisto()), livre.valor());
    }

    @Test
    void calcularComPoucoDinheiroTest() {
        limiteGastoService.atualizar(new LimiteGastoRequestDTO(true, 100, false, 0));

        var livre = livreParaGastarService.calcular(new BigDecimal("-500000.00"), LocalDate.now());

        Assertions.assertNotNull(livre.limite());
        Assertions.assertEquals(RegraDoLimite.SALDO, livre.regra());
        Assertions.assertEquals(livre.saldoAtual().add(livre.receitas()).subtract(livre.comprometido()), livre.valor());
    }

    @Test
    void calcularSemLimiteTest() {
        desligarLimite();

        var livre = Assertions.assertDoesNotThrow(() -> livreParaGastarService.calcular(saldoDoTotal(), LocalDate.now()));
        Assertions.assertNotNull(livre);

        var partes = livre.faturas().add(livre.recorrentes()).add(livre.agendados()).add(livre.aportes());

        Assertions.assertNull(livre.limite());
        Assertions.assertEquals(partes, livre.comprometido());
        Assertions.assertEquals(livre.saldoAtual().add(livre.receitas()).subtract(partes), livre.valor());
    }

    @Test
    void calcularNoUltimoDiaDoMesTest() {
        desligarLimite();

        var livre = livreParaGastarService.calcular(new BigDecimal("500000.00"), YearMonth.now().atEndOfMonth());

        Assertions.assertEquals(1, livre.diasRestantes());
        Assertions.assertEquals(livre.valor(), livre.porDia());
    }

    @Test
    void calcularFaltandoDinheiroTest() {
        var livre = livreParaGastarService.calcular(new BigDecimal("-500000.00"), LocalDate.now());

        Assertions.assertTrue(livre.valor().signum() < 0);
        Assertions.assertNull(livre.porDia());
    }

    @Test
    void calcularComFaturaPagaTest() {
        desligarLimite();

        var primeiroDia = YearMonth.now().atDay(1);
        var idCartao = buscar(cartaoRepository, cartao -> cartao.getNome().equals("Aurora Platinum")).getId();
        var antes = livreParaGastarService.calcular(saldoDoTotal(), primeiroDia);

        var fatura = faturaService.salvarPagamento("%s-%s".formatted(idCartao, YearMonth.now()));
        var depois = livreParaGastarService.calcular(saldoDoTotal(), primeiroDia);

        Assertions.assertTrue(fatura.total().signum() > 0);
        Assertions.assertEquals(antes.faturas().subtract(fatura.total()), depois.faturas());
        Assertions.assertEquals(antes.valor(), depois.valor());
    }

    @Test
    void calcularComDespesaNaContaTest() {
        var valor = new BigDecimal("100.00");
        var antes = livreParaGastarService.calcular(saldoDoTotal(), LocalDate.now());

        salvarDespesa("Despesa fora do comum", valor, LocalDate.now());

        Assertions.assertEquals(antes.valor().subtract(valor), livreParaGastarService.calcular(saldoDoTotal(), LocalDate.now()).valor());
    }

    @Test
    void calcularComRecorrenteSemanalTest() {
        var valor = new BigDecimal("50.00");
        var primeiroDia = YearMonth.now().atDay(1);
        var fim = YearMonth.now().atEndOfMonth();
        var antes = livreParaGastarService.calcular(saldoDoTotal(), primeiroDia).recorrentes();

        recorrenteService.salvar(new RecorrenteRequestDTO(
                TipoRecorrente.DESPESA,
                "Aula de violão",
                valor,
                idCategoria(),
                Frequencia.SEMANAL,
                primeiroDia,
                idConta(),
                SituacaoRecorrente.ATIVO,
                false,
                null));

        salvarDespesa("Aula de violão", valor, primeiroDia);

        var semanasRestantes = (fim.getDayOfMonth() - 1) / 7;
        var depois = livreParaGastarService.calcular(saldoDoTotal(), primeiroDia).recorrentes();

        Assertions.assertEquals(antes.add(valor.multiply(BigDecimal.valueOf(semanasRestantes))), depois);
    }

    private void desligarLimite() {
        limiteGastoService.atualizar(new LimiteGastoRequestDTO(false, 80, false, 10));
    }

    private void salvarDespesa(String descricao, BigDecimal valor, LocalDate data) {
        lancamentoService.salvar(new LancamentoRequestDTO(
                descricao,
                valor,
                TipoLancamento.DESPESA,
                SituacaoLancamento.PAGO,
                FormaLancamento.PIX,
                data,
                idCategoria(),
                idConta(),
                null,
                null,
                null));
    }

    private BigDecimal saldoDoTotal() {
        return contaRepository.somarSaldoDoTotal();
    }

    private UUID idConta() {
        return buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId();
    }

    private UUID idCategoria() {
        return buscar(categoriaRepository, categoria -> categoria.getNome().equals("Compras")).getId();
    }
}