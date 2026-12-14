package br.com.prismaapi.service.previsao;

import br.com.prismaapi.enums.Situacao;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.previsao.GastoVariavelDoCartao;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PrevisaoCartaoService {

    private final FaturaService faturaService;

    public boolean noCredito(Cartao cartao) {
        return cartao != null && cartao.getTipo() == TipoCartao.CREDITO;
    }

    public boolean compraNoCredito(Lancamento lancamento) {
        return lancamento.getTipo() == TipoLancamento.DESPESA && noCredito(lancamento.getCartao());
    }

    public List<GastoVariavelDoCartao> variaveisPorCartao(Collection<Lancamento> despesasDaBase, Map<UUID, BigDecimal> recorrentesPorCartao, BigDecimal variavelMensal, int mesesDaBase) {
        var gastos = despesasDaBase.stream()
                .filter(this::compraNoCredito)
                .filter(despesa -> despesa.getCartao().getSituacao() == Situacao.ATIVO)
                .collect(Collectors.groupingBy(despesa -> despesa.getCartao().getId()))
                .values()
                .stream()
                .map(despesas -> variavelDoCartao(despesas, recorrentesPorCartao, mesesDaBase))
                .filter(gasto -> gasto.mensal().signum() > 0)
                .toList();

        return limitar(gastos, variavelMensal);
    }

    public NavigableMap<LocalDate, BigDecimal> comprasPorVencimento(Collection<Lancamento> compras, List<GastoVariavelDoCartao> variaveis, LocalDate hoje, LocalDate fim) {
        var porVencimento = new TreeMap<LocalDate, BigDecimal>();

        compras.stream()
                .filter(this::compraNoCredito)
                .filter(compra -> compra.getDataPagamentoFatura() == null)
                .forEach(compra -> porVencimento.merge(faturaService.vencimentoDaCompra(compra.getCartao(), compra.getData()), compra.getValor(), BigDecimal::add));

        variaveis.forEach(gasto -> distribuir(gasto, hoje.plusDays(1), fim, porVencimento));

        return new TreeMap<>(porVencimento.tailMap(hoje, true));
    }

    private GastoVariavelDoCartao variavelDoCartao(List<Lancamento> despesas, Map<UUID, BigDecimal> recorrentesPorCartao, int mesesDaBase) {
        var cartao = despesas.getFirst().getCartao();
        var recorrentes = recorrentesPorCartao.getOrDefault(cartao.getId(), BigDecimal.ZERO);
        var variavel = ValorUtil.somar(despesas.stream().map(Lancamento::getValor)).subtract(recorrentes);

        return new GastoVariavelDoCartao(cartao, variavel.divide(BigDecimal.valueOf(mesesDaBase), 10, RoundingMode.HALF_UP));
    }

    private List<GastoVariavelDoCartao> limitar(List<GastoVariavelDoCartao> gastos, BigDecimal variavelMensal) {
        var total = ValorUtil.somar(gastos.stream().map(GastoVariavelDoCartao::mensal));

        if (total.compareTo(variavelMensal) <= 0) return gastos;

        return gastos.stream()
                .map(gasto -> new GastoVariavelDoCartao(gasto.cartao(), gasto.mensal().multiply(variavelMensal).divide(total, 10, RoundingMode.HALF_UP)))
                .toList();
    }

    private void distribuir(GastoVariavelDoCartao gasto, LocalDate inicio, LocalDate fim, Map<LocalDate, BigDecimal> porVencimento) {
        for (var dia = inicio; !dia.isAfter(fim); dia = dia.plusDays(1)) {
            var doDia = gasto.mensal().divide(BigDecimal.valueOf(dia.lengthOfMonth()), 10, RoundingMode.HALF_UP);
            porVencimento.merge(faturaService.vencimentoDaCompra(gasto.cartao(), dia), doDia, BigDecimal::add);
        }
    }
}