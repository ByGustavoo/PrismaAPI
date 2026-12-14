package br.com.prismaapi.model.mapper.meta;

import br.com.prismaapi.model.dto.meta.AtualizarMetaRequestDTO;
import br.com.prismaapi.model.dto.meta.MetaRequestDTO;
import br.com.prismaapi.model.dto.meta.MetaResponseDTO;
import br.com.prismaapi.model.entity.meta.Meta;
import br.com.prismaapi.model.entity.metapreco.MetaPreco;
import br.com.prismaapi.model.mapper.metapreco.MetaPrecoMapper;
import br.com.prismaapi.model.mapper.texto.TextoMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.time.LocalDate;
import java.util.List;

@Mapper(componentModel = "spring", uses = {MetaPrecoMapper.class, TextoMapper.class})
public interface MetaMapper {

    @Mapping(target = "id", source = "meta.id")
    @Mapping(target = "historico", source = "historico")
    @Mapping(target = "dataCriacao", source = "dataCriacao")
    MetaResponseDTO toDTO(Meta meta, LocalDate dataCriacao, List<MetaPreco> historico);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "url", qualifiedByName = "textoOuNulo")
    @Mapping(target = "urlImagem", qualifiedByName = "textoOuNulo")
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    Meta toEntity(MetaRequestDTO metaRequestDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "url", qualifiedByName = "textoOuNulo")
    @Mapping(target = "urlImagem", qualifiedByName = "textoOuNulo")
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    void updateEntity(AtualizarMetaRequestDTO atualizarMetaRequestDTO, @MappingTarget Meta meta);
}