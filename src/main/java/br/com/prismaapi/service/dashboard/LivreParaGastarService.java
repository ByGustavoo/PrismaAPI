package br.com.prismaapi.service.dashboard;

import br.com.prismaapi.enums.RegraDoLimite;
import br.com.prismaapi.enums.SituacaoFatura;
import br.com.prismaapi.model.dto.dashboard.livre.LivreParaGastarResponseDTO;
import br.com.prismaapi.model.dto.fatura.FaturaCartaoResponseDTO;
import br.com.prismaapi.model.dto.limitegasto.GastosDoMes;
import br.com.prismaapi.model.dto.limitegasto.LimiteDoMes;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.recorrente.Recorrente;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.service.limitegasto.GastosDoMesService;
import br.com.prismaapi.service.limitegasto.LimiteGastoService;
import br.com.prismaapi.service.previsao.MovimentosPrevistosService;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class LivreParaGastarService {

    private final FaturaService faturaService;
    private final CartaoRepository cartaoRepository;
    private final LimiteGastoService limiteGastoService;
    private final GastosDoMesService gastosDoMesService;
    private final RecorrenteRepository recorrenteRepository;
    private final LancamentoRepository lancamentoRepository;
    private final MovimentosPrevistosService movimentosPrevistosService;

    @Transactional(readOnly = true)
    public LivreParaGastarResponseDTO calcular(BigDecimal saldoAtual, LocalDate hoje) {
        var mes = YearMonth.from(hoje);
        var fim = mes.atEndOfMonth();
        var faturas = faturasDoTotal(hoje);
        var emAberto = movimentosPrevistosService.emAbertoNoMes(mes);
        var recorrentes = recorrenteRepository.buscarComOrigemECategoria();
        var lancamentos = lancamentoRepository.buscarComOrigemEntre(mes.atDay(1).minusDays(3), fim.plusDays(3));

        var receitas = somar(emAberto, movimentosPrevistosService::receitaDoTotal)
                .add(movimentosPrevistosService.receitasAReceber(recorrentes, lancamentos, hoje, fim));

        return montar(
                ValorUtil.dinheiro(saldoAtual),
                ValorUtil.dinheiro(receitas),
                somarFaturas(faturas, hoje, fim),
                ValorUtil.dinheiro(recorrentesAPagar(recorrentes, lancamentos, hoje, fim)),
                somar(emAberto, movimentosPrevistosService::despesaDoTotal),
                somar(emAberto, movimentosPrevistosService::aporte),
                somarFaturas(faturas, fim.plusDays(1), mes.plusMonths(1).atEndOfMonth()),
                hoje,
                fim);
    }

    private LivreParaGastarResponseDTO montar(BigDecimal saldoAtual, BigDecimal receitas, BigDecimal faturas, BigDecimal recorrentes, BigDecimal agendados, BigDecimal aportes, BigDecimal proximasFaturas, LocalDate hoje, LocalDate fim) {
        var comprometido = ValorUtil.somarEmReais(Stream.of(faturas, recorrentes, agendados, aportes));
        var disponivel = saldoAtual.add(receitas).subtract(comprometido);
        var gastos = gastosDoMesService.calcular(hoje);
        var limite = limiteGastoService.doMes(gastos);
        var limiteQueVale = limite.filter(doMes -> sobraDoLimite(doMes, gastos).compareTo(disponivel) <= 0);
        var valor = limiteQueVale.map(doMes -> sobraDoLimite(doMes, gastos)).orElse(disponivel);
        var diasRestantes = fim.getDayOfMonth() - hoje.getDayOfMonth() + 1;

        return new LivreParaGastarResponseDTO(
                valor,
                porDia(valor, diasRestantes),
                diasRestantes,
                fim,
                limiteQueVale.map(LimiteDoMes::regra).orElse(RegraDoLimite.SALDO),
                limite.map(LimiteDoMes::percentual).orElse(null),
                limite.map(LimiteDoMes::valor).orElse(null),
                gastos.feito(),
                gastos.previsto(),
                saldoAtual,
                receitas,
                comprometido,
                faturas,
                recorrentes,
                agendados,
                aportes,
                proximasFaturas);
    }

    private BigDecimal sobraDoLimite(LimiteDoMes limite, GastosDoMes gastos) {
        return limite.valor().subtract(gastos.feito()).subtract(gastos.previsto());
    }

    private BigDecimal porDia(BigDecimal valor, int diasRestantes) {
        return valor.signum() > 0 ? valor.divide(BigDecimal.valueOf(diasRestantes), 2, RoundingMode.DOWN) : null;
    }

    private List<FaturaCartaoResponseDTO> faturasDoTotal(LocalDate hoje) {
        var cartoes = cartaoRepository.buscarComConta()
                .stream()
                .filter(this::pagoPeloTotal)
                .toList();

        return faturaService.faturasRecentes(cartoes, hoje)
                .stream()
                .filter(fatura -> fatura.situacao() != SituacaoFatura.VENCIDA)
                .toList();
    }

    private BigDecimal recorrentesAPagar(List<Recorrente> recorrentes, List<Lancamento> lancamentos, LocalDate hoje, LocalDate fim) {
        var despesas = movimentosPrevistosService.despesasDoTotal(recorrentes)
                .stream()
                .filter(despesa -> despesa.getCartao() == null || pagoPeloTotal(despesa.getCartao()))
                .toList();

        return ValorUtil.somar(movimentosPrevistosService.despesasPorSaida(despesas, lancamentos, hoje, fim)
                .headMap(fim, true)
                .values()
                .stream());
    }

    private BigDecimal somarFaturas(List<FaturaCartaoResponseDTO> faturas, LocalDate inicio, LocalDate fim) {
        return ValorUtil.somarEmReais(faturas.stream()
                .filter(fatura -> !fatura.dataVencimento().isBefore(inicio) && !fatura.dataVencimento().isAfter(fim))
                .map(FaturaCartaoResponseDTO::valorRestante));
    }

    private BigDecimal somar(List<Lancamento> lancamentos, Predicate<Lancamento> criterio) {
        return ValorUtil.somarEmReais(lancamentos.stream()
                .filter(criterio)
                .map(Lancamento::getValor));
    }

    private boolean pagoPeloTotal(Cartao cartao) {
        return cartao.getConta() == null || movimentosPrevistosService.pesaNoTotal(cartao.getConta());
    }
}