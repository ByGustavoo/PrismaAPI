package br.com.prismaapi.model.dto.recorrente.projection;

import br.com.prismaapi.enums.TipoLancamento;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CobrancaSemRecorrenteProjecao(

        String descricao,

        TipoLancamento tipo,

        LocalDate data,

        BigDecimal valor

) {}
