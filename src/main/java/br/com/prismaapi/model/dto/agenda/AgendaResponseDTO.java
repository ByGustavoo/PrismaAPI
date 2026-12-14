package br.com.prismaapi.model.dto.agenda;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Schema(description = "Representa a agenda de um mês: o saldo e os movimentos de cada dia.")
public record AgendaResponseDTO(

        @JsonFormat(pattern = "yyyy-MM")
        YearMonth mes,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate hoje,

        @Schema(description = "Saldo de hoje das contas que entram no total")
        BigDecimal saldoAtual,

        @Schema(description = "Saldo no começo do primeiro dia do mês")
        BigDecimal saldoInicial,

        BigDecimal entradas,

        BigDecimal saidas,

        @Schema(description = "Parte das entradas que ainda não aconteceu")
        BigDecimal aReceber,

        @Schema(description = "Parte das saídas que ainda não aconteceu")
        BigDecimal aPagar,

        BigDecimal saldoFinal,

        MenorSaldoDoDiaResponseDTO menorSaldo,

        @Schema(description = "Gasto médio por mês sem data certa, que fica fora dos saldos")
        BigDecimal gastoVariavelMedio,

        Boolean temReceitaRecorrente,

        List<DiaAgendaResponseDTO> dias

) {}