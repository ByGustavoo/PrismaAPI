package br.com.prismaapi.model.dto.fatura;

import br.com.prismaapi.model.dto.categoria.CategoriaResponseDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Representa um item de fatura: uma despesa lançada no cartão, inclusive a lançada por uma despesa recorrente, ou a parcela de uma compra parcelada.")
public record ItemFaturaResponseDTO(

        String id,

        String descricao,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data,

        BigDecimal valor,

        @JsonInclude(JsonInclude.Include.ALWAYS)
        CategoriaResponseDTO categoria,

        ParcelaItemFaturaResponseDTO parcela,

        UUID idRecorrente,

        Boolean paga

) {}