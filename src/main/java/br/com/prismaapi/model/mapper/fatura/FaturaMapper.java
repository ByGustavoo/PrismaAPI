package br.com.prismaapi.model.mapper.fatura;

import br.com.prismaapi.model.dto.dashboard.fatura.FaturaResponseDTO;
import br.com.prismaapi.model.dto.fatura.DetalheFaturaResponseDTO;
import br.com.prismaapi.model.dto.fatura.FaturaCartaoResponseDTO;
import br.com.prismaapi.model.dto.fatura.ItemFaturaResponseDTO;
import br.com.prismaapi.model.dto.fatura.ParcelaItemFaturaResponseDTO;
import br.com.prismaapi.model.entity.compraparcelada.CompraParcelada;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.mapper.categoria.CategoriaMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.math.BigDecimal;
import java.util.List;

@Mapper(componentModel = "spring", uses = CategoriaMapper.class)
public interface FaturaMapper {

    @Mapping(target = "itens", source = "itens")
    DetalheFaturaResponseDTO toDetalheDTO(FaturaCartaoResponseDTO fatura, List<ItemFaturaResponseDTO> itens);

    FaturaResponseDTO toResumoDTO(FaturaCartaoResponseDTO fatura);

    @Mapping(target = "parcela", ignore = true)
    @Mapping(target = "idRecorrente", source = "recorrente.id")
    @Mapping(target = "paga", expression = "java(lancamento.getDataPagamentoFatura() != null)")
    ItemFaturaResponseDTO toItemDTO(Lancamento lancamento);

    @Mapping(target = "paga", source = "paga")
    @Mapping(target = "idRecorrente", ignore = true)
    @Mapping(target = "valor", source = "valor")
    @Mapping(target = "parcela", source = "parcela")
    @Mapping(target = "data", source = "compraParcelada.dataCompra")
    @Mapping(target = "descricao", source = "compraParcelada.descricao")
    @Mapping(target = "categoria", source = "compraParcelada.categoria")
    @Mapping(target = "id", expression = "java(compraParcelada.getId() + \"-\" + parcela.numero())")
    ItemFaturaResponseDTO toItemParceladoDTO(CompraParcelada compraParcelada, ParcelaItemFaturaResponseDTO parcela, BigDecimal valor, Boolean paga);
}