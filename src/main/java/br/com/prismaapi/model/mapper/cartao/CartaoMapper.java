package br.com.prismaapi.model.mapper.cartao;

import br.com.prismaapi.model.dto.cartao.CartaoDTO;
import br.com.prismaapi.model.dto.cartao.SalvarCartaoDTO;
import br.com.prismaapi.model.dto.conta.OrigemDTO;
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
    CartaoDTO toDTO(Cartao cartao, BigDecimal limiteComprometido);

    @Mapping(target = "grupo", constant = "CARTAO")
    @Mapping(target = "tipoCartao", source = "tipo")
    OrigemDTO toOrigemDTO(Cartao cartao);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "bandeira", qualifiedByName = "textoOuNulo")
    @Mapping(target = "ultimosDigitos", qualifiedByName = "textoOuNulo")
    Cartao toEntity(SalvarCartaoDTO salvarCartaoDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "bandeira", qualifiedByName = "textoOuNulo")
    @Mapping(target = "ultimosDigitos", qualifiedByName = "textoOuNulo")
    void updateEntity(SalvarCartaoDTO salvarCartaoDTO, @MappingTarget Cartao cartao);
}