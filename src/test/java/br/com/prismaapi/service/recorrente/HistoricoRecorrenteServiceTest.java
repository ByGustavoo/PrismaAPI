package br.com.prismaapi.service.recorrente;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.recorrente.Recorrente;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@SpringBootTest
class HistoricoRecorrenteServiceTest extends AbstractTest {

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private RecorrenteRepository recorrenteRepository;

    @Autowired
    private HistoricoRecorrenteService historicoRecorrenteService;

    @Test
    void montarSemHistoricoTest() {
        var assinatura = recorrente("Armazenamento em nuvem");

        var historicos = Assertions.assertDoesNotThrow(() -> historicoRecorrenteService.montar(List.of(assinatura), LocalDate.now()));
        Assertions.assertNull(historicos.get(assinatura.getId()));
    }

    @Test
    void montarAumentoTest() {
        var assinatura = recorrente("Streaming");
        var cobrancas = ligar(assinatura, "45.90", "45.90", "55.90", "55.90");

        var historico = historicoRecorrenteService.montar(List.of(assinatura), LocalDate.now()).get(assinatura.getId());

        Assertions.assertTrue(historico.quantidade() >= 4);
        Assertions.assertEquals(0, new BigDecimal("10.00").compareTo(historico.mudanca().diferenca()));
        Assertions.assertEquals(0, new BigDecimal("21.79").compareTo(historico.mudanca().percentual()));
        Assertions.assertEquals(cobrancas.get(2).getData(), historico.mudanca().data());
    }

    @Test
    void montarQuedaTest() {
        var assinatura = recorrente("Streaming");
        ligar(assinatura, "55.90", "55.90", "39.90");

        var historico = historicoRecorrenteService.montar(List.of(assinatura), LocalDate.now()).get(assinatura.getId());

        Assertions.assertEquals(0, new BigDecimal("-16.00").compareTo(historico.mudanca().diferenca()));
    }

    @Test
    void montarCobrancaIsoladaTest() {
        var assinatura = recorrente("Streaming");
        ligar(assinatura, "55.90", "79.90", "55.90", "55.90");

        var historico = historicoRecorrenteService.montar(List.of(assinatura), LocalDate.now()).get(assinatura.getId());

        Assertions.assertNull(historico.mudanca());
        Assertions.assertEquals(0, new BigDecimal("79.90").compareTo(historico.maiorValor()));
    }

    @Test
    void montarForaDasAssinaturasTest() {
        var despesa = recorrente("Aluguel");
        ligar(despesa, "2200.00", "2350.00");

        var historico = historicoRecorrenteService.montar(List.of(despesa), LocalDate.now()).get(despesa.getId());

        Assertions.assertTrue(historico.quantidade() >= 2);
        Assertions.assertNull(historico.mudanca());
    }

    @Test
    void montarPelaDescricaoTest() {
        var assinatura = recorrente("Streaming");
        var lancamentosSoltos = lancamentoRepository.findAll()
                .stream()
                .filter(lancamento -> lancamento.getDescricao().equals("Streaming") && lancamento.getRecorrente() == null)
                .filter(lancamento -> !lancamento.getData().isAfter(LocalDate.now()) && lancamento.getData().isAfter(LocalDate.now().minusMonths(12)))
                .count();

        var historico = historicoRecorrenteService.montar(List.of(assinatura), LocalDate.now()).get(assinatura.getId());

        Assertions.assertTrue(lancamentosSoltos > 0);
        Assertions.assertEquals(lancamentosSoltos, historico.quantidade().longValue());
    }

    @Test
    void ehAssinaturaTest() {
        Assertions.assertTrue(historicoRecorrenteService.ehAssinatura(recorrente("Streaming")));
        Assertions.assertFalse(historicoRecorrenteService.ehAssinatura(recorrente("Aluguel")));
    }

    private Recorrente recorrente(String descricao) {
        return buscar(recorrenteRepository, recorrente -> recorrente.getDescricao().equals(descricao));
    }

    private List<Lancamento> ligar(Recorrente recorrente, String... valores) {
        var hoje = LocalDate.now();
        var lancamentos = lancamentoRepository.findAll()
                .stream()
                .filter(lancamento -> lancamento.getDescricao().equals(recorrente.getDescricao()))
                .filter(lancamento -> !lancamento.getData().isAfter(hoje) && lancamento.getData().isAfter(hoje.minusMonths(12)))
                .sorted(Comparator.comparing(Lancamento::getData))
                .toList();
        var ligados = lancamentos.subList(lancamentos.size() - valores.length, lancamentos.size());

        for (var indice = 0; indice < valores.length; indice++) {
            ligados.get(indice).setRecorrente(recorrente);
            ligados.get(indice).setValor(new BigDecimal(valores[indice]));
        }

        lancamentoRepository.saveAll(ligados);
        return ligados;
    }
}
