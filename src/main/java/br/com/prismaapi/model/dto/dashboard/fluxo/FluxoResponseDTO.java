package br.com.prismaapi.model.dto.dashboard.fluxo;

import java.math.BigDecimal;

public record FluxoResponseDTO(

        String rotulo,

        BigDecimal receitas,

        BigDecimal despesas

) {}