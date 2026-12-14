package br.com.prismaapi.model.mapper.preferenciasavisos;

import br.com.prismaapi.enums.TipoAviso;
import br.com.prismaapi.model.dto.aviso.PreferenciasAvisosRequestDTO;
import br.com.prismaapi.model.dto.aviso.PreferenciasAvisosResponseDTO;
import br.com.prismaapi.model.entity.preferenciasavisos.PreferenciasAvisos;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;
import java.util.Set;

@Mapper(componentModel = "spring")
public interface PreferenciasAvisosMapper {

    PreferenciasAvisosResponseDTO toDTO(PreferenciasAvisos preferenciasAvisos);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    PreferenciasAvisos toEntity(PreferenciasAvisosRequestDTO preferenciasAvisosRequestDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    void updateEntity(PreferenciasAvisosRequestDTO preferenciasAvisosRequestDTO, @MappingTarget PreferenciasAvisos preferenciasAvisos);

    default List<TipoAviso> toLista(Set<TipoAviso> tipos) {
        return tipos == null ? null : tipos.stream().sorted().toList();
    }
}