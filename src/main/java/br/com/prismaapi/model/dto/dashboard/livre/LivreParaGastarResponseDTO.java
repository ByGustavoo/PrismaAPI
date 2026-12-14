package br.com.prismaapi.model.dto.dashboard.livre;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Representa quanto do saldo ainda pode ser gasto até o fim do mês corrente, depois do que já está comprometido.")
public record LivreParaGastarResponseDTO(

        @Schema(description = "Saldo atual mais receitas, menos o comprometido. Negativo quando falta dinheiro para fechar o mês.")
        BigDecimal valor,

        @Schema(description = "Valor dividido pelos dias restantes. Omitido quando não sobra nada.")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        BigDecimal porDia,

        @Schema(description = "Dias até o fim do mês, contando hoje.")
        Integer diasRestantes,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate dataFinal,

        BigDecimal saldoAtual,

        @Schema(description = "Receitas em aberto e recorrentes que ainda vão cair no mês.")
        BigDecimal receitas,

        @Schema(description = "Soma de faturas, recorrentes, agendados e aportes.")
        BigDecimal comprometido,

        @Schema(description = "O que falta pagar das faturas que vencem de hoje até o fim do mês.")
        BigDecimal faturas,

        @Schema(description = "Despesas recorrentes ainda sem lançamento que saem da conta até o fim do mês.")
        BigDecimal recorrentes,

        @Schema(description = "Despesas pendentes e agendadas em conta até o fim do mês, inclusive as vencidas.")
        BigDecimal agendados,

        @Schema(description = "Transferências em aberto para fora do saldo total.")
        BigDecimal aportes,

        @Schema(description = "O que já soma nas faturas que vencem no mês seguinte. Não entra na conta.")
        BigDecimal proximasFaturas

) {}