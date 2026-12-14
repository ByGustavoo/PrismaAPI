package br.com.prismaapi.model.dto.dashboard.livre;

import br.com.prismaapi.enums.RegraDoLimite;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Representa quanto ainda pode ser gasto até o fim do mês corrente, pelo limite de gastos ou, sem ele, pelo saldo.")
public record LivreParaGastarResponseDTO(

        @Schema(description = "Limite menos o gasto feito e o previsto, ou saldo atual mais receitas menos o comprometido, o que for menor. Negativo quando o limite foi passado ou falta dinheiro para fechar o mês.")
        BigDecimal valor,

        @Schema(description = "Valor dividido pelos dias restantes. Omitido quando não sobra nada.")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        BigDecimal porDia,

        @Schema(description = "Dias até o fim do mês, contando hoje.")
        Integer diasRestantes,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate dataFinal,

        @Schema(description = "De onde saiu o valor. SALDO quando não há limite ou quando o dinheiro disponível é menor que ele.")
        RegraDoLimite regra,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Percentual da regra que define o limite: a parte da renda ou o quanto a menos que o costume.")
        Integer percentual,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Limite de gastos do mês. Omitido quando nenhuma regra está ligada ou tem base para o cálculo.")
        BigDecimal limite,

        @Schema(description = "Despesas já feitas no mês, com a compra no crédito na data dela e a parcela em cada mês desde a compra.")
        BigDecimal gastoFeito,

        @Schema(description = "Despesas agendadas e pendentes do mês e recorrentes ainda sem lançamento.")
        BigDecimal gastoPrevisto,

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