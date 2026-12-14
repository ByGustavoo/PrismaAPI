package br.com.prismaapi.model.mapper.orcamento;

import br.com.prismaapi.model.dto.orcamento.OrcamentoRequestDTO;
import br.com.prismaapi.model.dto.orcamento.OrcamentoResponseDTO;
import br.com.prismaapi.model.entity.categoria.Categoria;
import br.com.prismaapi.model.entity.orcamento.Orcamento;
import br.com.prismaapi.model.mapper.categoria.CategoriaMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring", uses = CategoriaMapper.class)
public interface OrcamentoMapper {

    OrcamentoResponseDTO toDTO(Orcamento orcamento);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "categoria", source = "categoria")
    @Mapping(target = "dataAtualizacao", ignore = true)
    Orcamento toEntity(OrcamentoRequestDTO orcamentoRequestDTO, Categoria categoria);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "categoria", source = "categoria")
    @Mapping(target = "dataAtualizacao", ignore = true)
    void updateEntity(OrcamentoRequestDTO orcamentoRequestDTO, Categoria categoria, @MappingTarget Orcamento orcamento);
}