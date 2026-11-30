package br.com.prismaapi.model.dto.fatura;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public final class ValoresPorMesDaFatura {

    private final Map<YearMonth, Long> quantidades = new HashMap<>();
    private final Map<YearMonth, BigDecimal> pagos = new HashMap<>();
    private final NavigableMap<YearMonth, BigDecimal> totais = new TreeMap<>();

    public void somarDespesas(YearMonth mes, BigDecimal total, BigDecimal pago, Long quantidade) {
        totais.merge(mes, total, BigDecimal::add);
        pagos.merge(mes, pago, BigDecimal::add);
        quantidades.merge(mes, quantidade, Long::sum);
    }

    public void somarParcela(YearMonth mes, BigDecimal valor, boolean paga) {
        totais.merge(mes, valor, BigDecimal::add);
        quantidades.merge(mes, 1L, Long::sum);

        if (paga) {
            pagos.merge(mes, valor, BigDecimal::add);
        }
    }

    public NavigableMap<YearMonth, BigDecimal> totaisDesde(YearMonth desde) {
        return desde != null ? totais.tailMap(desde, true) : totais;
    }

    public BigDecimal pago(YearMonth mes) {
        return pagos.getOrDefault(mes, BigDecimal.ZERO);
    }

    public Long quantidade(YearMonth mes) {
        return quantidades.get(mes);
    }
}