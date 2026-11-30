package br.com.prismaapi.model.mapper.telaoculta;

import br.com.prismaapi.enums.Tela;
import br.com.prismaapi.model.entity.telaoculta.TelaOculta;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TelaOcultaMapper {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "tela", source = "tela")
    TelaOculta toEntity(Tela tela);
}