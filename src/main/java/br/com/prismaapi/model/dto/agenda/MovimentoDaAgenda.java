package br.com.prismaapi.model.dto.agenda;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MovimentoDaAgenda(

        LocalDate data,

        EventoAgendaResponseDTO evento

) {

    public BigDecimal valor() {
        return evento.valor();
    }
}