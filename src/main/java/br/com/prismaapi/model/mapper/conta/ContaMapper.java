package br.com.prismaapi.model.mapper.conta;

import br.com.prismaapi.model.dto.conta.ContaRequestDTO;
import br.com.prismaapi.model.dto.conta.ContaResponseDTO;
import br.com.prismaapi.model.dto.conta.OrigemResponseDTO;
import br.com.prismaapi.model.entity.conta.Conta;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ContaMapper {

    ContaResponseDTO toDTO(Conta conta);

    @Mapping(target = "grupo", constant = "CONTA")
    @Mapping(target = "tipoCartao", ignore = true)
    OrigemResponseDTO toOrigemDTO(Conta conta);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    Conta toEntity(ContaRequestDTO contaRequestDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    void updateEntity(ContaRequestDTO contaRequestDTO, @MappingTarget Conta conta);

}
