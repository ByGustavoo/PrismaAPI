package br.com.prismaapi.model.mapper.movimentacaoinvestimento;

import br.com.prismaapi.model.dto.investimento.MovimentacaoInvestimentoDTO;
import br.com.prismaapi.model.dto.investimento.SalvarAcaoDTO;
import br.com.prismaapi.model.dto.investimento.SalvarAporteInvestimentoDTO;
import br.com.prismaapi.model.dto.investimento.SalvarCompraAcaoDTO;
import br.com.prismaapi.model.dto.investimento.SalvarCotacaoAcaoDTO;
import br.com.prismaapi.model.dto.investimento.SalvarInvestimentoDTO;
import br.com.prismaapi.model.dto.investimento.SalvarResgateInvestimentoDTO;
import br.com.prismaapi.model.dto.investimento.SalvarSaldoInvestimentoDTO;
import br.com.prismaapi.model.dto.investimento.SalvarVendaAcaoDTO;
import br.com.prismaapi.model.entity.conta.Conta;
import br.com.prismaapi.model.entity.investimento.Investimento;
import br.com.prismaapi.model.entity.movimentacaoinvestimento.MovimentacaoInvestimento;
import br.com.prismaapi.model.mapper.texto.TextoMapper;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.math.BigDecimal;
import java.time.LocalDate;

@Mapper(componentModel = "spring", uses = TextoMapper.class)
public interface MovimentacaoInvestimentoMapper {

    @Mapping(target = "id", source = "movimentacao.id")
    @Mapping(target = "valor", source = "valorExibido")
    @Mapping(target = "saldoApos", source = "saldoApos")
    @Mapping(target = "tipo", source = "movimentacao.tipo")
    @Mapping(target = "data", source = "movimentacao.data")
    @Mapping(target = "aportadoApos", source = "aportadoApos")
    @Mapping(target = "taxas", source = "movimentacao.taxas")
    @Mapping(target = "idConta", source = "movimentacao.conta.id")
    @Mapping(target = "quantidadeApos", source = "quantidadeApos")
    @Mapping(target = "nomeConta", source = "movimentacao.conta.nome")
    @Mapping(target = "descricao", source = "movimentacao.descricao")
    @Mapping(target = "quantidade", source = "movimentacao.quantidade")
    @Mapping(target = "precoUnitario", source = "movimentacao.precoUnitario")
    MovimentacaoInvestimentoDTO toDTO(MovimentacaoInvestimento movimentacao, BigDecimal valorExibido, BigDecimal saldoApos, BigDecimal aportadoApos, BigDecimal quantidadeApos);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "taxas", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "tipo", constant = "APORTE")
    @Mapping(target = "quantidade", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "investimento", ignore = true)
    @Mapping(target = "precoUnitario", ignore = true)
    @Mapping(target = "saldoInformado", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "textoOuNulo")
    MovimentacaoInvestimento toEntity(SalvarAporteInvestimentoDTO salvarAporteInvestimentoDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "taxas", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "tipo", constant = "RESGATE")
    @Mapping(target = "quantidade", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "investimento", ignore = true)
    @Mapping(target = "precoUnitario", ignore = true)
    @Mapping(target = "saldoInformado", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "textoOuNulo")
    MovimentacaoInvestimento toEntity(SalvarResgateInvestimentoDTO salvarResgateInvestimentoDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "valor", ignore = true)
    @Mapping(target = "taxas", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "quantidade", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "investimento", ignore = true)
    @Mapping(target = "precoUnitario", ignore = true)
    @Mapping(target = "tipo", constant = "RENDIMENTO")
    @Mapping(target = "saldoInformado", source = "valorAtual")
    @Mapping(target = "descricao", qualifiedByName = "textoOuNulo")
    MovimentacaoInvestimento toEntity(SalvarSaldoInvestimentoDTO salvarSaldoInvestimentoDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "valor", source = "valor")
    @Mapping(target = "tipo", constant = "APORTE")
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "investimento", ignore = true)
    @Mapping(target = "saldoInformado", ignore = true)
    @Mapping(target = "descricao", source = "salvarCompraAcaoDTO.descricao", qualifiedByName = "textoOuNulo")
    MovimentacaoInvestimento toEntity(SalvarCompraAcaoDTO salvarCompraAcaoDTO, BigDecimal valor);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "valor", source = "valor")
    @Mapping(target = "tipo", constant = "RESGATE")
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "investimento", ignore = true)
    @Mapping(target = "saldoInformado", ignore = true)
    @Mapping(target = "descricao", source = "salvarVendaAcaoDTO.descricao", qualifiedByName = "textoOuNulo")
    MovimentacaoInvestimento toEntity(SalvarVendaAcaoDTO salvarVendaAcaoDTO, BigDecimal valor);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "valor", ignore = true)
    @Mapping(target = "taxas", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "quantidade", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "investimento", ignore = true)
    @Mapping(target = "tipo", constant = "RENDIMENTO")
    @Mapping(target = "precoUnitario", source = "salvarCotacaoAcaoDTO.cotacao")
    @Mapping(target = "saldoInformado", source = "saldoInformado")
    @Mapping(target = "descricao", source = "salvarCotacaoAcaoDTO.descricao", qualifiedByName = "textoOuNulo")
    MovimentacaoInvestimento toEntity(SalvarCotacaoAcaoDTO salvarCotacaoAcaoDTO, BigDecimal saldoInformado);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "tipo", constant = "APORTE")
    @Mapping(target = "data", source = "dataInicio")
    @Mapping(target = "valor", source = "aportado")
    @Mapping(target = "descricao", constant = "Aplicação inicial")
    MovimentacaoInvestimento toAplicacaoInicial(SalvarInvestimentoDTO salvarInvestimentoDTO);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "data", source = "data")
    @Mapping(target = "tipo", constant = "RENDIMENTO")
    @Mapping(target = "saldoInformado", source = "salvarInvestimentoDTO.valorAtual")
    @Mapping(target = "descricao", constant = "Saldo informado no cadastro")
    MovimentacaoInvestimento toSaldoDoCadastro(SalvarInvestimentoDTO salvarInvestimentoDTO, LocalDate data);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "valor", source = "valor")
    @Mapping(target = "tipo", constant = "APORTE")
    @Mapping(target = "descricao", constant = "Primeira compra")
    @Mapping(target = "taxas", source = "salvarAcaoDTO.taxas")
    @Mapping(target = "data", source = "salvarAcaoDTO.dataInicio")
    @Mapping(target = "quantidade", source = "salvarAcaoDTO.quantidade")
    @Mapping(target = "precoUnitario", source = "salvarAcaoDTO.precoUnitario")
    MovimentacaoInvestimento toPrimeiraCompra(SalvarAcaoDTO salvarAcaoDTO, BigDecimal valor);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "data", source = "data")
    @Mapping(target = "tipo", constant = "RENDIMENTO")
    @Mapping(target = "saldoInformado", source = "saldoInformado")
    @Mapping(target = "precoUnitario", source = "salvarAcaoDTO.cotacao")
    @Mapping(target = "descricao", constant = "Cotação informada no cadastro")
    MovimentacaoInvestimento toCotacaoDoCadastro(SalvarAcaoDTO salvarAcaoDTO, BigDecimal saldoInformado, LocalDate data);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "data", source = "data")
    @Mapping(target = "tipo", constant = "RENDIMENTO")
    @Mapping(target = "quantidade", source = "quantidade")
    @Mapping(target = "precoUnitario", source = "precoUnitario")
    @Mapping(target = "saldoInformado", source = "saldoInformado")
    MovimentacaoInvestimento toPosicaoInformada(BigDecimal quantidade, BigDecimal saldoInformado, BigDecimal precoUnitario, LocalDate data);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "conta", source = "conta")
    @Mapping(target = "investimento", source = "investimento")
    void vincular(Investimento investimento, Conta conta, @MappingTarget MovimentacaoInvestimento movimentacao);
}