package br.com.prismaapi.model.dto.recorrente;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Representa as receitas e despesas recorrentes com os totais por mês e os vencimentos próximos já calculados.")
public record ResumoRecorrentesResponseDTO(

        List<RecorrenteResponseDTO> itens,

        BigDecimal custoMensal,

        BigDecimal custoAnual,

        BigDecimal receitaMensal,

        List<RecorrenteResponseDTO> vencendoEmBreve,

        @Schema(description = "Assinaturas ativas que ficaram mais caras nos últimos 12 meses.")
        Integer aumentos,

        @Schema(description = "Quanto essas assinaturas passaram a custar a mais por ano.")
        BigDecimal aumentoAnual

) {}