package br.com.prismaapi.model.mapper.categoria;

import br.com.prismaapi.model.dto.categoria.CategoriaResponseDTO;
import br.com.prismaapi.model.dto.dashboard.gasto.categoria.GastoCategoriaResponseDTO;
import br.com.prismaapi.model.dto.dashboard.projection.GastoCategoriaProjecao;
import br.com.prismaapi.model.entity.categoria.Categoria;
import br.com.prismaapi.util.ValorUtil;
import org.mapstruct.Mapper;

import java.math.BigDecimal;

@Mapper(componentModel = "spring")
public interface CategoriaMapper {

    CategoriaResponseDTO toDTO(Categoria categoria);

    default GastoCategoriaResponseDTO toGastoDTO(GastoCategoriaProjecao gasto, BigDecimal total) {
        return new GastoCategoriaResponseDTO(
                toDTO(gasto.categoria()),
                ValorUtil.dinheiro(gasto.valor()),
                ValorUtil.fracao(gasto.valor(), total));
    }

}
