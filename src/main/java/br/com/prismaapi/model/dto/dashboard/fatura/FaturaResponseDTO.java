package br.com.prismaapi.model.dto.dashboard.fatura;

import br.com.prismaapi.enums.SituacaoFatura;
import java.math.BigDecimal;

public record FaturaResponseDTO(

        BigDecimal total,

        BigDecimal valorRestante,

        String nomeCartao,

        String mes,

        String dataVencimento,

        SituacaoFatura situacao

) {}