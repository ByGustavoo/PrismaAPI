package br.com.prismaapi.model.mapper.limitegasto;

import br.com.prismaapi.model.dto.limitegasto.GastosDoMes;
import br.com.prismaapi.model.dto.limitegasto.LimiteGastoRequestDTO;
import br.com.prismaapi.model.dto.limitegasto.LimiteGastoResponseDTO;
import br.com.prismaapi.model.entity.limitegasto.LimiteGasto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface LimiteGastoMapper {

    LimiteGastoResponseDTO toDTO(LimiteGasto limiteGasto, GastosDoMes gastosDoMes, String mes);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    LimiteGasto toEntity(LimiteGastoRequestDTO limiteGastoRequestDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    void updateEntity(LimiteGastoRequestDTO limiteGastoRequestDTO, @MappingTarget LimiteGasto limiteGasto);
}