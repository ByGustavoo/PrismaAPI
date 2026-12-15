package br.com.prismaapi.service.aviso;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.FormaLancamento;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.TipoAviso;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.lancamento.LancamentoRequestDTO;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.repository.categoria.CategoriaRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import br.com.prismaapi.service.lancamento.LancamentoService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;

@SpringBootTest
class DerivacaoAvisosServiceTest extends AbstractTest {

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private LancamentoService lancamentoService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private DerivacaoAvisosService derivacaoAvisosService;

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private RecorrenteRepository recorrenteRepository;

    @Test
    void derivarTest() {
        var avisos = Assertions.assertDoesNotThrow(() -> derivacaoAvisosService.derivar(LocalDate.now()));
        Assertions.assertNotNull(avisos);
    }

    @Test
    void derivarDiaNegativoTest() {
        var vencimento = YearMonth.now().atEndOfMonth();

        lancamentoService.salvar(new LancamentoRequestDTO(
                "Reforma",
                new BigDecimal("900000.00"),
                TipoLancamento.DESPESA,
                SituacaoLancamento.AGENDADO,
                FormaLancamento.PIX,
                vencimento,
                buscar(categoriaRepository, categoria -> categoria.getNome().equals("Compras")).getId(),
                buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId(),
                null,
                null,
                null));

        var avisos = derivacaoAvisosService.derivar(LocalDate.now())
                .stream()
                .filter(aviso -> aviso.tipo() == TipoAviso.DIA_NEGATIVO_PREVISTO)
                .toList();

        Assertions.assertEquals(1, avisos.size());
        Assertions.assertEquals(vencimento, avisos.getFirst().data());
        Assertions.assertEquals("/planejamento/agenda?dia=" + vencimento, avisos.getFirst().rota());
    }

    @Test
    void derivarRotaDosLancamentosTest() {
        var avisos = derivacaoAvisosService.derivar(LocalDate.now())
                .stream()
                .filter(aviso -> aviso.id().startsWith("aviso-lancamento-"))
                .toList();

        Assertions.assertFalse(avisos.isEmpty());
        avisos.forEach(aviso -> Assertions.assertEquals("/lancamentos?editar=" + aviso.id().substring("aviso-lancamento-".length()), aviso.rota()));
    }

    @Test
    void derivarAssinaturaMaisCaraTest() {
        var assinatura = buscar(recorrenteRepository, recorrente -> recorrente.getDescricao().equals("Streaming"));
        var hoje = LocalDate.now();
        var cobrancas = lancamentoRepository.findAll()
                .stream()
                .filter(lancamento -> lancamento.getDescricao().equals("Streaming") && !lancamento.getData().isAfter(hoje))
                .sorted(Comparator.comparing(Lancamento::getData).reversed())
                .limit(2)
                .toList();

        cobrancas.getLast().setRecorrente(assinatura);
        cobrancas.getLast().setValor(new BigDecimal("55.90"));
        cobrancas.getFirst().setRecorrente(assinatura);
        cobrancas.getFirst().setValor(new BigDecimal("65.90"));
        cobrancas.getFirst().setData(hoje);
        lancamentoRepository.saveAll(cobrancas);

        var avisos = derivacaoAvisosService.derivar(hoje)
                .stream()
                .filter(aviso -> aviso.tipo() == TipoAviso.ASSINATURA_MAIS_CARA)
                .toList();

        Assertions.assertEquals(1, avisos.size());
        Assertions.assertEquals(0, new BigDecimal("120.00").compareTo(avisos.getFirst().valor()));
        Assertions.assertEquals("/planejamento/recorrentes?recorrente=" + assinatura.getId(), avisos.getFirst().rota());
    }
}
