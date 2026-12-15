package br.com.prismaapi.model.dto.agenda;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SaldoDoDia(

        LocalDate data,

        BigDecimal saldo

) {}