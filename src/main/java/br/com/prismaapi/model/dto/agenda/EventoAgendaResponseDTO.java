package br.com.prismaapi.model.dto.agenda;

import br.com.prismaapi.enums.SituacaoEventoAgenda;
import br.com.prismaapi.enums.TipoEventoAgenda;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Representa um movimento da agenda. O valor é positivo quando entra e negativo quando sai.")
public record EventoAgendaResponseDTO(

        TipoEventoAgenda tipo,

        String descricao,

        BigDecimal valor,

        SituacaoEventoAgenda situacao,

        Boolean recorrente,

        @JsonFormat(pattern = "yyyy-MM-dd")
        @Schema(description = "Data em que o movimento venceu, só quando está atrasado")
        LocalDate dataOriginal,

        @Schema(description = "Parte da fatura que vem de recorrentes ainda sem lançamento")
        BigDecimal recorrentesPrevistas,

        String rota

) {}