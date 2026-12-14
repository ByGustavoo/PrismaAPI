package br.com.prismaapi.model.dto.dashboard.gasto.categoria;

import br.com.prismaapi.model.dto.categoria.CategoriaResponseDTO;
import java.math.BigDecimal;

public record GastoCategoriaResponseDTO(

        CategoriaResponseDTO categoria,

        BigDecimal valor,

        BigDecimal participacao

) {}