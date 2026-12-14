package br.com.prismaapi.model.dto.agenda;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Representa um dia da agenda, com o saldo no começo e no fim dele.")
public record DiaAgendaResponseDTO(

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data,

        BigDecimal saldoInicial,

        BigDecimal saldoFinal,

        List<EventoAgendaResponseDTO> eventos

) {}