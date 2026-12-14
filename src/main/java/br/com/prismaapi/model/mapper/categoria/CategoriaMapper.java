package br.com.prismaapi.model.mapper.categoria;

import br.com.prismaapi.model.dto.categoria.CategoriaResponseDTO;
import br.com.prismaapi.model.entity.categoria.Categoria;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoriaMapper {

    CategoriaResponseDTO toDTO(Categoria categoria);

}
