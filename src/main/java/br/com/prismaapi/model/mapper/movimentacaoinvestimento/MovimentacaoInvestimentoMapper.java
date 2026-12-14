package br.com.prismaapi.model.mapper.movimentacaoinvestimento;

import br.com.prismaapi.model.dto.investimento.AcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.AporteInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.CompraAcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.CotacaoAcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.InvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.MovimentacaoInvestimentoResponseDTO;
import br.com.prismaapi.model.dto.investimento.ResgateInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.SaldoInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.VendaAcaoRequestDTO;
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
    MovimentacaoInvestimentoResponseDTO toDTO(MovimentacaoInvestimento movimentacao, BigDecimal valorExibido, BigDecimal saldoApos, BigDecimal aportadoApos, BigDecimal quantidadeApos);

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
    MovimentacaoInvestimento toEntity(AporteInvestimentoRequestDTO aporteInvestimentoRequestDTO);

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
    MovimentacaoInvestimento toEntity(ResgateInvestimentoRequestDTO resgateInvestimentoRequestDTO);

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
    MovimentacaoInvestimento toEntity(SaldoInvestimentoRequestDTO saldoInvestimentoRequestDTO);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "valor", source = "valor")
    @Mapping(target = "tipo", constant = "APORTE")
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "investimento", ignore = true)
    @Mapping(target = "saldoInformado", ignore = true)
    @Mapping(target = "descricao", source = "compraAcaoRequestDTO.descricao", qualifiedByName = "textoOuNulo")
    MovimentacaoInvestimento toEntity(CompraAcaoRequestDTO compraAcaoRequestDTO, BigDecimal valor);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "valor", source = "valor")
    @Mapping(target = "tipo", constant = "RESGATE")
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "investimento", ignore = true)
    @Mapping(target = "saldoInformado", ignore = true)
    @Mapping(target = "descricao", source = "vendaAcaoRequestDTO.descricao", qualifiedByName = "textoOuNulo")
    MovimentacaoInvestimento toEntity(VendaAcaoRequestDTO vendaAcaoRequestDTO, BigDecimal valor);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "valor", ignore = true)
    @Mapping(target = "taxas", ignore = true)
    @Mapping(target = "conta", ignore = true)
    @Mapping(target = "quantidade", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "investimento", ignore = true)
    @Mapping(target = "tipo", constant = "RENDIMENTO")
    @Mapping(target = "precoUnitario", source = "cotacaoAcaoRequestDTO.cotacao")
    @Mapping(target = "saldoInformado", source = "saldoInformado")
    @Mapping(target = "descricao", source = "cotacaoAcaoRequestDTO.descricao", qualifiedByName = "textoOuNulo")
    MovimentacaoInvestimento toEntity(CotacaoAcaoRequestDTO cotacaoAcaoRequestDTO, BigDecimal saldoInformado);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "tipo", constant = "APORTE")
    @Mapping(target = "data", source = "dataInicio")
    @Mapping(target = "valor", source = "aportado")
    @Mapping(target = "descricao", constant = "Aplicação inicial")
    MovimentacaoInvestimento toAplicacaoInicial(InvestimentoRequestDTO investimentoRequestDTO);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "data", source = "data")
    @Mapping(target = "tipo", constant = "RENDIMENTO")
    @Mapping(target = "saldoInformado", source = "investimentoRequestDTO.valorAtual")
    @Mapping(target = "descricao", constant = "Saldo informado no cadastro")
    MovimentacaoInvestimento toSaldoDoCadastro(InvestimentoRequestDTO investimentoRequestDTO, LocalDate data);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "valor", source = "valor")
    @Mapping(target = "tipo", constant = "APORTE")
    @Mapping(target = "descricao", constant = "Primeira compra")
    @Mapping(target = "taxas", source = "acaoRequestDTO.taxas")
    @Mapping(target = "data", source = "acaoRequestDTO.dataInicio")
    @Mapping(target = "quantidade", source = "acaoRequestDTO.quantidade")
    @Mapping(target = "precoUnitario", source = "acaoRequestDTO.precoUnitario")
    MovimentacaoInvestimento toPrimeiraCompra(AcaoRequestDTO acaoRequestDTO, BigDecimal valor);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "data", source = "data")
    @Mapping(target = "tipo", constant = "RENDIMENTO")
    @Mapping(target = "saldoInformado", source = "saldoInformado")
    @Mapping(target = "precoUnitario", source = "acaoRequestDTO.cotacao")
    @Mapping(target = "descricao", constant = "Cotação informada no cadastro")
    MovimentacaoInvestimento toCotacaoDoCadastro(AcaoRequestDTO acaoRequestDTO, BigDecimal saldoInformado, LocalDate data);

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