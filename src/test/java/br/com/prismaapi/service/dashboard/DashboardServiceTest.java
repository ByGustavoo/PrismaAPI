package br.com.prismaapi.service.dashboard;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.model.dto.dashboard.DashboardRequestDTO;
import br.com.prismaapi.model.dto.dashboard.variacao.VariacaoResponseDTO;
import br.com.prismaapi.service.investimento.InvestimentoService;
import br.com.prismaapi.util.ValorUtil;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.YearMonth;
import java.util.List;

@SpringBootTest
class DashboardServiceTest extends AbstractTest {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private InvestimentoService investimentoService;

    @Test
    void resumirTest() {
        var dashboard = Assertions.assertDoesNotThrow(() -> dashboardService.resumir(new DashboardRequestDTO(YearMonth.now().minusMonths(5), YearMonth.now())));
        Assertions.assertNotNull(dashboard);
    }

    @Test
    void resumirInvestimentosNoCorteTest() {
        var mes = YearMonth.now().minusMonths(6);
        var carteira = investimentoService.evolucaoNosMeses(List.of(mes)).getFirst();

        var dashboard = Assertions.assertDoesNotThrow(() -> dashboardService.resumir(new DashboardRequestDTO(mes, mes)));
        Assertions.assertEquals(ValorUtil.dinheiro(carteira.valor()), dashboard.totalInvestido());
        Assertions.assertEquals(VariacaoResponseDTO.entre(carteira.valor(), carteira.aportado()), dashboard.variacaoInvestimentos());
    }

    @Test
    void resumirLivreParaGastarTest() {
        var mesAtual = YearMonth.now();
        var corrente = dashboardService.resumir(new DashboardRequestDTO(mesAtual, mesAtual));

        Assertions.assertNotNull(corrente.livreParaGastar());
        Assertions.assertNotNull(corrente.livreParaGastar().regra());
        Assertions.assertEquals(corrente.saldoAtual(), corrente.livreParaGastar().saldoAtual());
        Assertions.assertNull(dashboardService.resumir(new DashboardRequestDTO(mesAtual.minusMonths(1), mesAtual)).livreParaGastar());
        Assertions.assertNull(dashboardService.resumir(new DashboardRequestDTO(mesAtual.minusMonths(1), mesAtual.minusMonths(1))).livreParaGastar());
    }
}