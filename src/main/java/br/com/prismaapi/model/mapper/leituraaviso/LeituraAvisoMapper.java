package br.com.prismaapi.model.mapper.leituraaviso;

import br.com.prismaapi.model.entity.leituraaviso.LeituraAviso;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.time.LocalDate;

@Mapper(componentModel = "spring")
public interface LeituraAvisoMapper {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "chave", source = "chave")
    @Mapping(target = "assinatura", source = "assinatura")
    @Mapping(target = "dataFimAdiamento", source = "dataFimAdiamento")
    void updateEntity(String chave, String assinatura, LocalDate dataFimAdiamento, @MappingTarget LeituraAviso leituraAviso);
}