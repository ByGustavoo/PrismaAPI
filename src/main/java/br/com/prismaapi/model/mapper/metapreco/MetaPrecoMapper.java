package br.com.prismaapi.model.mapper.metapreco;

import br.com.prismaapi.model.dto.metapreco.MetaPrecoRequestDTO;
import br.com.prismaapi.model.dto.metapreco.MetaPrecoResponseDTO;
import br.com.prismaapi.model.entity.meta.Meta;
import br.com.prismaapi.model.entity.metapreco.MetaPreco;
import br.com.prismaapi.model.mapper.texto.TextoMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = TextoMapper.class)
public interface MetaPrecoMapper {

    MetaPrecoResponseDTO toDTO(MetaPreco metaPreco);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "meta", source = "meta")
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "observacao", qualifiedByName = "textoOuNulo")
    MetaPreco toEntity(MetaPrecoRequestDTO metaPrecoRequestDTO, Meta meta);
}