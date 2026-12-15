package br.com.prismaapi.model.dto.retrospectiva;

import br.com.prismaapi.model.dto.dashboard.gasto.categoria.GastoCategoriaResponseDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "Representa a retrospectiva de um ano, com um bloco por cena; o bloco sem dado é omitido.")
public record RetrospectivaResponseDTO(

        Integer ano,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate dataInicial,

        @Schema(description = "Hoje, no ano corrente; 31 de dezembro, nos anos fechados.")
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate dataFinal,

        Boolean emAndamento,

        @Schema(description = "Meses do ano com ao menos uma receita ou despesa. Com menos de três, a retrospectiva vem sem os blocos.")
        Integer mesesComLancamentos,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        NumerosRetrospectivaResponseDTO numeros,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        List<MesRetrospectivaResponseDTO> meses,

        @Schema(description = "O mês fechado em que mais sobrou.")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        MesRetrospectivaResponseDTO melhorMes,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        List<GastoCategoriaResponseDTO> paraOndeFoi,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        DiaMaisCaroResponseDTO diaMaisCaro,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        ConclusoesRetrospectivaResponseDTO concluido,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        PatrimonioRetrospectivaResponseDTO patrimonio

) {}