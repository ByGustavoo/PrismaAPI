package br.com.prismaapi.service.previsao;

import br.com.prismaapi.enums.Situacao;
import br.com.prismaapi.enums.SituacaoRecorrente;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.model.dto.recorrente.RecorrentesLancadas;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.conta.Conta;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.recorrente.Recorrente;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class MovimentosPrevistosService {

    private final FaturaService faturaService;
    private final LancamentoRepository lancamentoRepository;
    private final PrevisaoCartaoService previsaoCartaoService;

    @Transactional(readOnly = true)
    public List<Lancamento> emAbertoNoMes(YearMonth mes) {
        return lancamentoRepository.buscarNaoPagosAte(mes.atEndOfMonth())
                .stream()
                .filter(lancamento -> !previsaoCartaoService.compraNoCredito(lancamento))
                .toList();
    }

    public List<Recorrente> despesasDoTotal(List<Recorrente> recorrentes) {
        return recorrentes.stream()
                .filter(recorrente -> ativa(recorrente, TipoRecorrente.DESPESA))
                .filter(despesa -> pesaNoTotal(despesa.getConta()) || previsaoCartaoService.noCredito(despesa.getCartao()))
                .toList();
    }

    public List<Recorrente> receitasDoTotal(List<Recorrente> recorrentes) {
        return recorrentes.stream()
                .filter(recorrente -> ativa(recorrente, TipoRecorrente.RECEITA))
                .filter(receita -> pesaNoTotal(receita.getConta()))
                .toList();
    }

    public BigDecimal receitasAReceber(List<Recorrente> recorrentes, List<Lancamento> lancamentos, LocalDate inicio, LocalDate fim) {
        var lancadas = RecorrentesLancadas.de(TipoLancamento.RECEITA, lancamentos);

        return ValorUtil.somar(receitasDoTotal(recorrentes)
                .stream()
                .flatMap(receita -> aLancar(receita, lancadas, inicio, fim).stream().map(_ -> receita.getValor())));
    }

    public BigDecimal despesasALancar(List<Recorrente> recorrentes, List<Lancamento> lancamentos, LocalDate inicio, LocalDate fim) {
        var lancadas = RecorrentesLancadas.de(TipoLancamento.DESPESA, lancamentos);

        return ValorUtil.somar(despesasDoTotal(recorrentes)
                .stream()
                .flatMap(despesa -> aLancar(despesa, lancadas, inicio, fim).stream().map(_ -> despesa.getValor())));
    }

    public NavigableMap<LocalDate, BigDecimal> despesasPorSaida(List<Recorrente> despesas, List<Lancamento> lancamentos, LocalDate inicio, LocalDate fim) {
        var saidas = new TreeMap<LocalDate, BigDecimal>();
        var lancadas = RecorrentesLancadas.de(TipoLancamento.DESPESA, lancamentos);

        despesas.forEach(despesa -> aLancar(despesa, lancadas, inicio, fim)
                .forEach(vencimento -> saidas.merge(dataDaSaida(despesa, vencimento), despesa.getValor(), BigDecimal::add)));

        return saidas;
    }

    public boolean receitaDoTotal(Lancamento lancamento) {
        return lancamento.getTipo() == TipoLancamento.RECEITA && pesaNoTotal(lancamento.getConta());
    }

    public boolean despesaDoTotal(Lancamento lancamento) {
        return lancamento.getTipo() == TipoLancamento.DESPESA && lancamento.getParcelaPaga() == null && (pesaNoTotal(lancamento.getConta()) || previsaoCartaoService.noCredito(lancamento.getCartao()));
    }

    public boolean aporte(Lancamento lancamento) {
        return lancamento.getTipo() == TipoLancamento.TRANSFERENCIA && pesaNoTotal(lancamento.getConta()) && !pesaNoTotal(lancamento.getContaDestino());
    }

    public boolean pesaNoTotal(Conta conta) {
        return conta != null && conta.getSituacao() == Situacao.ATIVO && Boolean.TRUE.equals(conta.getIncluirNoTotal());
    }

    public boolean pagoPeloTotal(Cartao cartao) {
        return cartao.getConta() == null || pesaNoTotal(cartao.getConta());
    }

    public List<LocalDate> aLancar(Recorrente recorrente, RecorrentesLancadas lancadas, LocalDate inicio, LocalDate fim) {
        return recorrente.getFrequencia()
                .ocorrenciasEntre(recorrente.getProximoVencimento(), inicio, fim, recorrente.getDiaVencimento())
                .stream()
                .filter(vencimento -> !lancadas.contem(recorrente, vencimento))
                .toList();
    }

    private LocalDate dataDaSaida(Recorrente despesa, LocalDate vencimento) {
        return previsaoCartaoService.noCredito(despesa.getCartao()) ? faturaService.vencimentoDaCompra(despesa.getCartao(), vencimento) : vencimento;
    }

    private boolean ativa(Recorrente recorrente, TipoRecorrente tipo) {
        return recorrente.getTipo() == tipo && recorrente.getSituacao() == SituacaoRecorrente.ATIVO;
    }
}