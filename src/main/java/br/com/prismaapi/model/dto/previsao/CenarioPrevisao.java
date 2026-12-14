package br.com.prismaapi.model.dto.previsao;

import br.com.prismaapi.model.entity.lancamento.Lancamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;

public record CenarioPrevisao(

        Map<YearMonth, List<Lancamento>> agendadosPorMes,

        NavigableMap<LocalDate, BigDecimal> recorrentes,

        NavigableMap<LocalDate, BigDecimal> parcelas,

        NavigableMap<LocalDate, BigDecimal> comprasCartao,

        BaseCalculoPrevisaoResponseDTO base,

        BigDecimal variavel

) {}