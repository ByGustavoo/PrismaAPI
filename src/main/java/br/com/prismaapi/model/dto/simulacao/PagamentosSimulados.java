package br.com.prismaapi.model.dto.simulacao;

import br.com.prismaapi.util.ValorUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.NavigableMap;

public record PagamentosSimulados(

        NavigableMap<LocalDate, BigDecimal> porData

) {

    public BigDecimal pagoAte(YearMonth mes) {
        return ValorUtil.somar(porData.headMap(mes.atEndOfMonth(), true).values().stream());
    }

    public int quantidadeAte(YearMonth mes) {
        return porData.headMap(mes.atEndOfMonth(), true).size();
    }

    public int quantidade() {
        return porData.size();
    }

    public YearMonth ultimoMes() {
        return YearMonth.from(porData.lastKey());
    }
}