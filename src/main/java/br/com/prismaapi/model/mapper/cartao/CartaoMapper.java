package br.com.prismaapi.model.mapper.cartao;

import br.com.prismaapi.model.dto.cartao.CartaoRequestDTO;
import br.com.prismaapi.model.dto.cartao.CartaoResponseDTO;
import br.com.prismaapi.model.dto.conta.OrigemResponseDTO;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.mapper.texto.TextoMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.math.BigDecimal;

@Mapper(componentModel = "spring", uses = TextoMapper.class)
public interface CartaoMapper {

    @Mapping(target = "idConta", source = "cartao.conta.id")
    @Mapping(target = "nomeConta", source = "cartao.conta.nome")
    @Mapping(target = "limiteComprometido", source = "limiteComprometido")
    CartaoResponseDTO toDTO(Cartao cartao, BigDecimal limiteComprometido);

    @Mapping(target = "grupo", constant = "CARTAO")
    @Mapping(target = "tipoCartao", source = "tipo")
    OrigemResponseDTO toOrigemDTO(Cartao cartao);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "bandeira", qualifiedByName = "textoOuNulo")
    @Mapping(target = "ultimosDigitos", qualifiedByName = "textoOuNulo")
    Cartao toEntity(CartaoRequestDTO cartaoRequestDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "bandeira", qualifiedByName = "textoOuNulo")
    @Mapping(target = "ultimosDigitos", qualifiedByName = "textoOuNulo")
    void updateEntity(CartaoRequestDTO cartaoRequestDTO, @MappingTarget Cartao cartao);
}