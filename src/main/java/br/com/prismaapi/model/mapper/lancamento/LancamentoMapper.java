package br.com.prismaapi.model.mapper.lancamento;

import br.com.prismaapi.enums.FormaLancamento;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.lancamento.InvestimentoLancamentoResponseDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoRequestDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoResponseDTO;
import br.com.prismaapi.model.dto.lancamento.ParcelaLancamentoResponseDTO;
import br.com.prismaapi.model.dto.lancamento.RecorrenteLancamentoResponseDTO;
import br.com.prismaapi.model.dto.lancamento.VinculosLancamento;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.categoria.Categoria;
import br.com.prismaapi.model.entity.conta.Conta;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.movimentacaoinvestimento.MovimentacaoInvestimento;
import br.com.prismaapi.model.entity.parcelapaga.ParcelaPaga;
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
public interface LancamentoMapper {

    @Mapping(target = "idContaDestino", source = "contaDestino.id")
    @Mapping(target = "recorrente", expression = "java(recorrente(lancamento))")
    @Mapping(target = "parcela", expression = "java(parcela(lancamento))")
    @Mapping(target = "idOrigem", expression = "java(idOrigem(lancamento))")
    @Mapping(target = "nomeOrigem", expression = "java(nomeOrigem(lancamento))")
    @Mapping(target = "investimento", expression = "java(investimento(lancamento))")
    @Mapping(target = "nomeContaDestino", expression = "java(nomeContaDestino(lancamento))")
    LancamentoResponseDTO toDTO(Lancamento lancamento);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "recorrente", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "parcelaPaga", ignore = true)
    @Mapping(target = "conta", source = "vinculos.conta")
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "cartao", source = "vinculos.cartao")
    @Mapping(target = "dataPagamentoFatura", ignore = true)
    @Mapping(target = "contaPagamentoFatura", ignore = true)
    @Mapping(target = "categoria", source = "vinculos.categoria")
    @Mapping(target = "movimentacaoInvestimento", ignore = true)
    @Mapping(target = "contaDestino", source = "vinculos.contaDestino")
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    Lancamento toEntity(LancamentoRequestDTO lancamentoRequestDTO, VinculosLancamento vinculos);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "recorrente", ignore = true)
    @Mapping(target = "dataCriacao", ignore = true)
    @Mapping(target = "parcelaPaga", ignore = true)
    @Mapping(target = "conta", source = "vinculos.conta")
    @Mapping(target = "dataAtualizacao", ignore = true)
    @Mapping(target = "cartao", source = "vinculos.cartao")
    @Mapping(target = "dataPagamentoFatura", ignore = true)
    @Mapping(target = "contaPagamentoFatura", ignore = true)
    @Mapping(target = "categoria", source = "vinculos.categoria")
    @Mapping(target = "movimentacaoInvestimento", ignore = true)
    @Mapping(target = "contaDestino", source = "vinculos.contaDestino")
    @Mapping(target = "observacoes", qualifiedByName = "textoOuNulo")
    void updateEntity(LancamentoRequestDTO lancamentoRequestDTO, VinculosLancamento vinculos, @MappingTarget Lancamento lancamento);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "conta", source = "conta")
    @Mapping(target = "valor", source = "valor")
    @Mapping(target = "forma", constant = "CONTA")
    @Mapping(target = "tipo", constant = "DESPESA")
    @Mapping(target = "situacao", constant = "PAGO")
    @Mapping(target = "descricao", source = "descricao")
    @Mapping(target = "categoria", source = "categoria")
    @Mapping(target = "parcelaPaga", source = "parcelaPaga")
    @Mapping(target = "data", source = "parcelaPaga.dataPagamento")
    Lancamento toPagamentoDeParcela(ParcelaPaga parcelaPaga, Conta conta, Categoria categoria, BigDecimal valor, String descricao);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "conta", source = "conta")
    @Mapping(target = "forma", constant = "CONTA")
    @Mapping(target = "situacao", constant = "PAGO")
    @Mapping(target = "descricao", source = "descricao")
    @Mapping(target = "tipo", constant = "TRANSFERENCIA")
    @Mapping(target = "data", source = "movimentacao.data")
    @Mapping(target = "contaDestino", source = "contaDestino")
    @Mapping(target = "valor", source = "movimentacao.valor")
    @Mapping(target = "movimentacaoInvestimento", source = "movimentacao")
    Lancamento toTransferenciaDeInvestimento(MovimentacaoInvestimento movimentacao, String descricao, Conta conta, Conta contaDestino);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "data", source = "data")
    @Mapping(target = "conta", source = "conta")
    @Mapping(target = "forma", source = "forma")
    @Mapping(target = "cartao", source = "cartao")
    @Mapping(target = "situacao", constant = "PAGO")
    @Mapping(target = "recorrente", source = "recorrente")
    @Mapping(target = "valor", source = "recorrente.valor")
    @Mapping(target = "categoria", source = "recorrente.categoria")
    @Mapping(target = "descricao", source = "recorrente.descricao")
    @Mapping(target = "tipo", expression = "java(TipoLancamento.valueOf(recorrente.getTipo().name()))")
    Lancamento toLancamentoDaRecorrente(Recorrente recorrente, Conta conta, Cartao cartao, LocalDate data, FormaLancamento forma);

    default UUID idOrigem(Lancamento lancamento) {
        if (lancamento.getConta() != null) return lancamento.getConta().getId();
        if (lancamento.getCartao() != null) return lancamento.getCartao().getId();
        return lancamento.getMovimentacaoInvestimento() != null ? lancamento.getMovimentacaoInvestimento().getInvestimento().getId() : null;
    }

    default String nomeOrigem(Lancamento lancamento) {
        if (lancamento.getConta() != null) return lancamento.getConta().getNome();
        if (lancamento.getCartao() != null) return lancamento.getCartao().getNome();
        return lancamento.getMovimentacaoInvestimento() != null ? lancamento.getMovimentacaoInvestimento().getInvestimento().getNome() : null;
    }

    default String nomeContaDestino(Lancamento lancamento) {
        if (lancamento.getContaDestino() != null) return lancamento.getContaDestino().getNome();
        return lancamento.getMovimentacaoInvestimento() != null && lancamento.getConta() != null ? lancamento.getMovimentacaoInvestimento().getInvestimento().getNome() : null;
    }

    default InvestimentoLancamentoResponseDTO investimento(Lancamento lancamento) {
        var movimentacao = lancamento.getMovimentacaoInvestimento();

        if (movimentacao == null) return null;

        return new InvestimentoLancamentoResponseDTO(movimentacao.getInvestimento().getId(), movimentacao.getTipo());
    }

    default RecorrenteLancamentoResponseDTO recorrente(Lancamento lancamento) {
        var recorrente = lancamento.getRecorrente();

        if (recorrente == null) return null;

        return new RecorrenteLancamentoResponseDTO(recorrente.getId(), recorrente.getFrequencia());
    }

    default ParcelaLancamentoResponseDTO parcela(Lancamento lancamento) {
        var pagamento = lancamento.getParcelaPaga();

        if (pagamento == null) return null;

        var compra = pagamento.getCompraParcelada();

        return new ParcelaLancamentoResponseDTO(compra.getId(), pagamento.getNumero().intValue(), compra.getParcelas().intValue());
    }
}