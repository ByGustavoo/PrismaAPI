package br.com.prismaapi.model.mapper.compraparcelada;

import br.com.prismaapi.model.dto.compraparcelada.CompraParceladaRequestDTO;
import br.com.prismaapi.model.dto.compraparcelada.CompraParceladaResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.PagamentoParcelaResponseDTO;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.categoria.Categoria;
import br.com.prismaapi.model.entity.compraparcelada.CompraParcelada;
import br.com.prismaapi.model.entity.parcelapaga.ParcelaPaga;
import br.com.prismaapi.model.mapper.categoria.CategoriaMapper;
import br.com.prismaapi.model.mapper.texto.TextoMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.time.LocalDate;
import java.time.YearMonth;

@Mapper(componentModel = "spring", uses = {CategoriaMapper.class, TextoMapper.class})
public interface CompraParceladaMapper {

    @Mapping(target = "idCartao", source = "cartao.id")
    @Mapping(target = "nomeCartao", source = "cartao.nome")
    CompraParceladaResponseDTO toDTO(CompraParcelada compraParcelada);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "cartao", source = "cartao")
    @Mapping(target = "categoria", source = "categoria")
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    CompraParcelada toEntity(CompraParceladaRequestDTO compraParceladaRequestDTO, Cartao cartao, Categoria categoria);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "cartao", source = "cartao")
    @Mapping(target = "categoria", source = "categoria")
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    void updateEntity(CompraParceladaRequestDTO compraParceladaRequestDTO, Cartao cartao, Categoria categoria, @MappingTarget CompraParcelada compraParcelada);

    @Mapping(target = "idCompra", source = "compraParcelada.id")
    PagamentoParcelaResponseDTO toPagamentoDTO(ParcelaPaga parcelaPaga);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "numero", source = "numero")
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataPagamento", source = "dataPagamento")
    @Mapping(target = "compraParcelada", source = "compraParcelada")
    ParcelaPaga toParcelaPaga(CompraParcelada compraParcelada, Short numero, LocalDate dataPagamento);

    default YearMonth toYearMonth(LocalDate data) {
        return data == null ? null : YearMonth.from(data);
    }

    default LocalDate toPrimeiroDia(YearMonth mes) {
        return mes == null ? null : mes.atDay(1);
    }
}