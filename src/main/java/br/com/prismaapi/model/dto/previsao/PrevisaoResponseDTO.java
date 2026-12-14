package br.com.prismaapi.model.dto.previsao;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Representa a previsão financeira: o resto do mês corrente e os próximos meses.")
public record PrevisaoResponseDTO(

        BigDecimal saldoAtual,

        MesPrevisaoResponseDTO restanteMesAtual,

        BigDecimal saldoInicial,

        List<MesPrevisaoResponseDTO> meses,

        BigDecimal saldoFinal,

        BigDecimal resultadoMedio,

        MenorSaldoResponseDTO menorSaldo,

        BaseCalculoPrevisaoResponseDTO base

) {}