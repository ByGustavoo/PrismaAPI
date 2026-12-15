package br.com.prismaapi.model.mapper.recorrente;

import br.com.prismaapi.enums.Frequencia;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.model.dto.lancamento.VinculosLancamento;
import br.com.prismaapi.model.dto.recorrente.HistoricoRecorrenteResponseDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrenteRequestDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrenteResponseDTO;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.recorrente.Recorrente;
import br.com.prismaapi.model.mapper.categoria.CategoriaMapper;
import br.com.prismaapi.model.mapper.texto.TextoMapper;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Mapper(componentModel = "spring", uses = {CategoriaMapper.class, TextoMapper.class})
public interface RecorrenteMapper {

    @Mapping(target = "idOrigem", expression = "java(idOrigem(recorrente))")
    @Mapping(target = "nomeOrigem", expression = "java(nomeOrigem(recorrente))")
    @Mapping(target = "proximoVencimento", source = "proximoVencimento")
    @Mapping(target = "assinatura", source = "assinatura")
    @Mapping(target = "custoAnual", source = "custoAnual")
    @Mapping(target = "historico", source = "historico")
    RecorrenteResponseDTO toDTO(Recorrente recorrente, LocalDate proximoVencimento, Boolean assinatura, BigDecimal custoAnual, HistoricoRecorrenteResponseDTO historico);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "conta", source = "vinculos.conta")
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "cartao", source = "vinculos.cartao")
    @Mapping(target = "diaVencimento", source = "diaVencimento")
    @Mapping(target = "categoria", source = "vinculos.categoria")
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    Recorrente toEntity(RecorrenteRequestDTO recorrenteRequestDTO, VinculosLancamento vinculos, Short diaVencimento);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "conta", source = "vinculos.conta")
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "cartao", source = "vinculos.cartao")
    @Mapping(target = "diaVencimento", source = "diaVencimento")
    @Mapping(target = "categoria", source = "vinculos.categoria")
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    void updateEntity(RecorrenteRequestDTO recorrenteRequestDTO, VinculosLancamento vinculos, Short diaVencimento, @MappingTarget Recorrente recorrente);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "frequencia", source = "frequencia")
    @Mapping(target = "situacao", constant = "ATIVO")
    @Mapping(target = "valor", source = "lancamento.valor")
    @Mapping(target = "conta", source = "lancamento.conta")
    @Mapping(target = "cartao", source = "lancamento.cartao")
    @Mapping(target = "diaVencimento", source = "diaVencimento")
    @Mapping(target = "lancarAutomaticamente", constant = "true")
    @Mapping(target = "categoria", source = "lancamento.categoria")
    @Mapping(target = "descricao", source = "lancamento.descricao")
    @Mapping(target = "proximoVencimento", source = "proximoVencimento")
    @Mapping(target = "tipo", expression = "java(TipoRecorrente.valueOf(lancamento.getTipo().name()))")
    Recorrente toRecorrente(Lancamento lancamento, Frequencia frequencia, Short diaVencimento, LocalDate proximoVencimento);

    default UUID idOrigem(Recorrente recorrente) {
        if (recorrente.getConta() != null) return recorrente.getConta().getId();
        return recorrente.getCartao() != null ? recorrente.getCartao().getId() : null;
    }

    default String nomeOrigem(Recorrente recorrente) {
        if (recorrente.getConta() != null) return recorrente.getConta().getNome();
        return recorrente.getCartao() != null ? recorrente.getCartao().getNome() : null;
    }
}