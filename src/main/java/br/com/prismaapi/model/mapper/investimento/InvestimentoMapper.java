package br.com.prismaapi.model.mapper.investimento;

import br.com.prismaapi.model.dto.investimento.AcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.AtualizarInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.InvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.InvestimentoResponseDTO;
import br.com.prismaapi.model.dto.investimento.MovimentacaoInvestimentoResponseDTO;
import br.com.prismaapi.model.entity.investimento.Investimento;
import br.com.prismaapi.model.mapper.texto.TextoMapper;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.math.BigDecimal;

@Mapper(componentModel = "spring", uses = TextoMapper.class)
public interface InvestimentoMapper {

    @Mapping(target = "precoMedio", source = "precoMedio")
    @Mapping(target = "dataAtualizacao", source = "investimento.dataUltimaMovimentacao")
    InvestimentoResponseDTO toDTO(Investimento investimento, BigDecimal precoMedio);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "codigo", ignore = true)
    @Mapping(target = "cotacao", ignore = true)
    @Mapping(target = "quantidade", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "dataUltimaMovimentacao", source = "dataInicio")
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    Investimento toEntity(InvestimentoRequestDTO investimentoRequestDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "cotacao", ignore = true)
    @Mapping(target = "quantidade", ignore = true)
    @Mapping(target = "aportado", constant = "0")
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "valorAtual", constant = "0")
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "classeAtivo", constant = "ACOES")
    @Mapping(target = "dataUltimaMovimentacao", source = "dataInicio")
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    Investimento toEntity(AcaoRequestDTO acaoRequestDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "cotacao", ignore = true)
    @Mapping(target = "aportado", ignore = true)
    @Mapping(target = "quantidade", ignore = true)
    @Mapping(target = "valorAtual", ignore = true)
    @Mapping(target = "dataInicio", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "dataUltimaMovimentacao", ignore = true)
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    void updateEntity(AtualizarInvestimentoRequestDTO atualizarInvestimentoRequestDTO, @MappingTarget Investimento investimento);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "cotacao", source = "cotacao")
    @Mapping(target = "dataInicio", source = "primeira.data")
    @Mapping(target = "aportado", source = "ultima.aportadoApos")
    @Mapping(target = "valorAtual", source = "ultima.saldoApos")
    @Mapping(target = "quantidade", source = "ultima.quantidadeApos")
    @Mapping(target = "dataUltimaMovimentacao", source = "ultima.data")
    void atualizarPosicao(MovimentacaoInvestimentoResponseDTO primeira, MovimentacaoInvestimentoResponseDTO ultima, BigDecimal cotacao, @MappingTarget Investimento investimento);
}