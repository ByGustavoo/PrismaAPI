package br.com.prismaapi.model.dto.recorrente.projection;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CobrancaRecorrenteProjecao(

        UUID idRecorrente,

        LocalDate data,

        BigDecimal valor

) {}
