package br.com.prismaapi.repository.lancamento;

import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.cartao.projection.DespesaCartaoProjecao;
import br.com.prismaapi.model.dto.dashboard.projection.GastoCategoriaProjecao;
import br.com.prismaapi.model.dto.dashboard.projection.MovimentoDiarioProjecao;
import br.com.prismaapi.model.dto.dashboard.projection.ResumoDoPeriodoProjecao;
import br.com.prismaapi.model.dto.dashboard.projection.ValorPorDataProjecao;
import br.com.prismaapi.model.dto.recorrente.projection.CobrancaRecorrenteProjecao;
import br.com.prismaapi.model.dto.recorrente.projection.CobrancaSemRecorrenteProjecao;
import br.com.prismaapi.model.dto.relatorio.projection.GastoOrigemProjecao;
import br.com.prismaapi.model.entity.conta.Conta;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LancamentoRepository extends JpaRepository<Lancamento, UUID>, JpaSpecificationExecutor<Lancamento>, LancamentoRepositoryCustom {

    @EntityGraph(attributePaths = {"categoria", "conta", "cartao", "contaDestino", "recorrente", "parcelaPaga.compraParcelada", "movimentacaoInvestimento.investimento"})
    Page<Lancamento> findAll(Specification<Lancamento> specification, Pageable pageable);

    @EntityGraph(attributePaths = "conta")
    List<Lancamento> findByParcelaPagaIdIn(Collection<UUID> parcelasPagasIds);

    @EntityGraph(attributePaths = {"conta", "contaDestino"})
    List<Lancamento> findByMovimentacaoInvestimentoInvestimentoId(UUID investimentoId);

    long countByContaIdOrContaDestinoIdOrContaPagamentoFaturaId(UUID contaId, UUID contaDestinoId, UUID contaPagamentoFaturaId);

    long countByCartaoId(UUID cartaoId);

    @Query("""
            SELECT lancamento
            FROM Lancamento lancamento
            LEFT JOIN FETCH lancamento.categoria
            LEFT JOIN FETCH lancamento.conta
            LEFT JOIN FETCH lancamento.cartao
            LEFT JOIN FETCH lancamento.contaDestino
            LEFT JOIN FETCH lancamento.recorrente
            LEFT JOIN FETCH lancamento.parcelaPaga pagamento
            LEFT JOIN FETCH pagamento.compraParcelada
            LEFT JOIN FETCH lancamento.movimentacaoInvestimento movimentacao
            LEFT JOIN FETCH movimentacao.investimento
            WHERE lancamento.id = :id
            """)
    Optional<Lancamento> buscarCompleto(@Param("id") UUID id);

    @Query("""
            SELECT new br.com.prismaapi.model.dto.dashboard.projection.ResumoDoPeriodoProjecao(
                       SUM(CASE WHEN lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.RECEITA AND lancamento.data BETWEEN :inicio AND :fim THEN lancamento.valor END),
                       SUM(CASE WHEN lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.DESPESA AND lancamento.data BETWEEN :inicio AND :fim THEN lancamento.valor END),
                       SUM(CASE WHEN lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.RECEITA AND lancamento.data BETWEEN :inicioAnterior AND :fimAnterior THEN lancamento.valor END),
                       SUM(CASE WHEN lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.DESPESA AND lancamento.data BETWEEN :inicioAnterior AND :fimAnterior THEN lancamento.valor END),
                       COUNT(CASE WHEN lancamento.data BETWEEN :inicio AND :fim THEN 1 END))
            FROM Lancamento lancamento
            WHERE lancamento.tipo <> br.com.prismaapi.enums.TipoLancamento.TRANSFERENCIA
              AND (lancamento.data BETWEEN :inicio AND :fim OR lancamento.data BETWEEN :inicioAnterior AND :fimAnterior)
            """)
    ResumoDoPeriodoProjecao resumirPeriodos(@Param("inicio") LocalDate inicio,
                                            @Param("fim") LocalDate fim,
                                            @Param("inicioAnterior") LocalDate inicioAnterior,
                                            @Param("fimAnterior") LocalDate fimAnterior);

    @Query("""
            SELECT new br.com.prismaapi.model.dto.dashboard.projection.MovimentoDiarioProjecao(
                       lancamento.data,
                       lancamento.tipo,
                       SUM(lancamento.valor))
            FROM Lancamento lancamento
            WHERE lancamento.tipo <> br.com.prismaapi.enums.TipoLancamento.TRANSFERENCIA
              AND lancamento.data BETWEEN :inicio AND :fim
            GROUP BY lancamento.data, lancamento.tipo
            """)
    List<MovimentoDiarioProjecao> agruparReceitasEDespesasPorDia(@Param("inicio") LocalDate inicio,
                                                                 @Param("fim") LocalDate fim);

    @Query("""
            SELECT lancamento
            FROM Lancamento lancamento
            LEFT JOIN FETCH lancamento.categoria
            WHERE lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.DESPESA
              AND lancamento.data = :data
            ORDER BY lancamento.valor DESC, lancamento.descricao ASC
            """)
    List<Lancamento> buscarDespesasDoDia(@Param("data") LocalDate data);

    @Query("""
            SELECT new br.com.prismaapi.model.dto.dashboard.projection.GastoCategoriaProjecao(
                       categoria,
                       SUM(lancamento.valor))
            FROM Lancamento lancamento
            JOIN lancamento.categoria categoria
            WHERE lancamento.tipo = :tipo
              AND lancamento.data BETWEEN :inicio AND :fim
            GROUP BY categoria
            ORDER BY SUM(lancamento.valor) DESC
            """)
    List<GastoCategoriaProjecao> agruparPorCategoria(@Param("tipo") TipoLancamento tipo,
                                                     @Param("inicio") LocalDate inicio,
                                                     @Param("fim") LocalDate fim);

    @Query("""
            SELECT new br.com.prismaapi.model.dto.dashboard.projection.ValorPorDataProjecao(
                       lancamento.data,
                       SUM(CASE
                               WHEN lancamento.tipo <> br.com.prismaapi.enums.TipoLancamento.TRANSFERENCIA
                                AND conta.situacao = br.com.prismaapi.enums.Situacao.ATIVO
                                AND conta.incluirNoTotal = TRUE
                                AND (lancamento.situacao = br.com.prismaapi.enums.SituacaoLancamento.PAGO OR lancamento.data > :hoje)
                               THEN (CASE WHEN lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.RECEITA THEN lancamento.valor ELSE -lancamento.valor END)
                               WHEN lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.DESPESA
                                AND cartao.tipo = br.com.prismaapi.enums.TipoCartao.CREDITO
                                AND lancamento.data > :hoje
                                AND lancamento.dataPagamentoFatura IS NULL
                               THEN -lancamento.valor
                               WHEN lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.TRANSFERENCIA
                                AND conta.situacao = br.com.prismaapi.enums.Situacao.ATIVO
                                AND conta.incluirNoTotal = TRUE
                                AND (destino IS NULL OR destino.situacao <> br.com.prismaapi.enums.Situacao.ATIVO OR destino.incluirNoTotal = FALSE)
                                AND (lancamento.situacao = br.com.prismaapi.enums.SituacaoLancamento.PAGO OR lancamento.data > :hoje)
                               THEN -lancamento.valor
                               WHEN lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.TRANSFERENCIA
                                AND destino.situacao = br.com.prismaapi.enums.Situacao.ATIVO
                                AND destino.incluirNoTotal = TRUE
                                AND (conta IS NULL OR conta.situacao <> br.com.prismaapi.enums.Situacao.ATIVO OR conta.incluirNoTotal = FALSE)
                                AND (lancamento.situacao = br.com.prismaapi.enums.SituacaoLancamento.PAGO OR lancamento.data > :hoje)
                               THEN lancamento.valor
                               ELSE 0
                           END))
            FROM Lancamento lancamento
            LEFT JOIN lancamento.conta conta
            LEFT JOIN lancamento.cartao cartao
            LEFT JOIN lancamento.contaDestino destino
            WHERE lancamento.data > :inicio
              AND lancamento.data <= :fim
            GROUP BY lancamento.data
            """)
    List<ValorPorDataProjecao> agruparMovimentosDoTotalPorDia(@Param("inicio") LocalDate inicio,
                                                              @Param("fim") LocalDate fim,
                                                              @Param("hoje") LocalDate hoje);

    @Query("""
            SELECT SUM(CASE
                           WHEN conta.situacao = br.com.prismaapi.enums.Situacao.ATIVO
                            AND conta.incluirNoTotal = TRUE
                            AND (destino IS NULL OR destino.situacao <> br.com.prismaapi.enums.Situacao.ATIVO OR destino.incluirNoTotal = FALSE)
                           THEN lancamento.valor
                           WHEN destino.situacao = br.com.prismaapi.enums.Situacao.ATIVO
                            AND destino.incluirNoTotal = TRUE
                            AND (conta IS NULL OR conta.situacao <> br.com.prismaapi.enums.Situacao.ATIVO OR conta.incluirNoTotal = FALSE)
                           THEN -lancamento.valor
                           ELSE 0
                       END)
            FROM Lancamento lancamento
            LEFT JOIN lancamento.conta conta
            LEFT JOIN lancamento.contaDestino destino
            WHERE lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.TRANSFERENCIA
              AND lancamento.data BETWEEN :inicio AND :fim
            """)
    BigDecimal somarInvestidoNoPeriodo(@Param("inicio") LocalDate inicio,
                                       @Param("fim") LocalDate fim);

    @Query("""
            SELECT new br.com.prismaapi.model.dto.dashboard.projection.ValorPorDataProjecao(
                       lancamento.dataPagamentoFatura,
                       SUM(lancamento.valor))
            FROM Lancamento lancamento
            JOIN lancamento.contaPagamentoFatura conta
            WHERE conta.situacao = br.com.prismaapi.enums.Situacao.ATIVO
              AND conta.incluirNoTotal = TRUE
              AND lancamento.dataPagamentoFatura > :inicio
              AND lancamento.dataPagamentoFatura <= :fim
            GROUP BY lancamento.dataPagamentoFatura
            """)
    List<ValorPorDataProjecao> agruparPagamentosDeFaturaDoTotalPorDia(@Param("inicio") LocalDate inicio,
                                                                      @Param("fim") LocalDate fim);

    @Query("""
            SELECT new br.com.prismaapi.model.dto.relatorio.projection.GastoOrigemProjecao(
                       conta.id,
                       conta.nome,
                       cartao.id,
                       cartao.nome,
                       SUM(lancamento.valor))
            FROM Lancamento lancamento
            LEFT JOIN lancamento.conta conta
            LEFT JOIN lancamento.cartao cartao
            WHERE lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.DESPESA
              AND lancamento.data BETWEEN :inicio AND :fim
            GROUP BY conta.id, conta.nome, cartao.id, cartao.nome
            ORDER BY SUM(lancamento.valor) DESC
            """)
    List<GastoOrigemProjecao> agruparDespesasPorOrigem(@Param("inicio") LocalDate inicio,
                                                       @Param("fim") LocalDate fim);

    @Query("""
            SELECT SUM(lancamento.valor)
            FROM Lancamento lancamento
            WHERE lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.DESPESA
              AND lancamento.cartao.id = :cartaoId
              AND lancamento.data BETWEEN :inicio AND :fim
              AND lancamento.dataPagamentoFatura IS NULL
            """)
    BigDecimal somarDespesasEmAbertoDoCartao(@Param("cartaoId") UUID cartaoId,
                                             @Param("inicio") LocalDate inicio,
                                             @Param("fim") LocalDate fim);

    @Modifying
    @Query("""
            UPDATE Lancamento lancamento
            SET lancamento.dataPagamentoFatura = :dataPagamento,
                lancamento.contaPagamentoFatura = :contaPagamento
            WHERE lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.DESPESA
              AND lancamento.cartao.id = :cartaoId
              AND lancamento.data BETWEEN :inicio AND :fim
              AND lancamento.dataPagamentoFatura IS NULL
            """)
    void marcarDespesasDoCartaoComoPagas(@Param("cartaoId") UUID cartaoId,
                                         @Param("inicio") LocalDate inicio,
                                         @Param("fim") LocalDate fim,
                                         @Param("dataPagamento") LocalDate dataPagamento,
                                         @Param("contaPagamento") Conta contaPagamento);

    @Modifying
    @Query("""
            UPDATE Lancamento lancamento
            SET lancamento.dataPagamentoFatura = NULL,
                lancamento.contaPagamentoFatura = NULL
            WHERE lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.DESPESA
              AND lancamento.cartao.id = :cartaoId
              AND lancamento.data BETWEEN :inicio AND :fim
              AND lancamento.dataPagamentoFatura IS NOT NULL
            """)
    void desmarcarDespesasDoCartao(@Param("cartaoId") UUID cartaoId,
                                   @Param("inicio") LocalDate inicio,
                                   @Param("fim") LocalDate fim);

    @Query("""
            SELECT new br.com.prismaapi.model.dto.cartao.projection.DespesaCartaoProjecao(
                       cartao.id,
                       lancamento.data,
                       SUM(lancamento.valor),
                       SUM(CASE WHEN lancamento.dataPagamentoFatura IS NOT NULL THEN lancamento.valor END),
                       COUNT(lancamento))
            FROM Lancamento lancamento
            JOIN lancamento.cartao cartao
            WHERE lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.DESPESA
              AND cartao.id IN :idsCartoes
              AND lancamento.data >= COALESCE(:inicio, lancamento.data)
            GROUP BY cartao.id, lancamento.data
            """)
    List<DespesaCartaoProjecao> agruparDespesasDosCartoes(@Param("idsCartoes") List<UUID> idsCartoes,
                                                          @Param("inicio") LocalDate inicio);

    @Query("""
            SELECT lancamento
            FROM Lancamento lancamento
            LEFT JOIN FETCH lancamento.categoria
            LEFT JOIN FETCH lancamento.contaPagamentoFatura
            WHERE lancamento.tipo = br.com.prismaapi.enums.TipoLancamento.DESPESA
              AND lancamento.cartao.id = :cartaoId
              AND lancamento.data BETWEEN :inicio AND :fim
            """)
    List<Lancamento> buscarDespesasDoCartao(@Param("cartaoId") UUID cartaoId,
                                            @Param("inicio") LocalDate inicio,
                                            @Param("fim") LocalDate fim);

    @Query("""
            SELECT lancamento
            FROM Lancamento lancamento
            LEFT JOIN FETCH lancamento.categoria
            LEFT JOIN FETCH lancamento.conta
            LEFT JOIN FETCH lancamento.cartao
            LEFT JOIN FETCH lancamento.contaDestino
            LEFT JOIN FETCH lancamento.recorrente
            LEFT JOIN FETCH lancamento.parcelaPaga pagamento
            LEFT JOIN FETCH pagamento.compraParcelada
            LEFT JOIN FETCH lancamento.movimentacaoInvestimento movimentacao
            LEFT JOIN FETCH movimentacao.investimento
            WHERE lancamento.data BETWEEN :inicio AND :fim
            ORDER BY lancamento.data DESC, lancamento.descricao ASC
            """)
    List<Lancamento> buscarRecentes(@Param("inicio") LocalDate inicio,
                                    @Param("fim") LocalDate fim,
                                    Pageable pageable);

    @Query("""
            SELECT lancamento
            FROM Lancamento lancamento
            LEFT JOIN FETCH lancamento.categoria
            LEFT JOIN FETCH lancamento.conta
            LEFT JOIN FETCH lancamento.cartao
            LEFT JOIN FETCH lancamento.contaDestino
            WHERE lancamento.situacao <> br.com.prismaapi.enums.SituacaoLancamento.PAGO
              AND lancamento.data <= :limite
            """)
    List<Lancamento> buscarNaoPagosAte(@Param("limite") LocalDate limite);

    @Query("""
            SELECT lancamento
            FROM Lancamento lancamento
            LEFT JOIN FETCH lancamento.conta
            LEFT JOIN FETCH lancamento.contaDestino
            LEFT JOIN FETCH lancamento.parcelaPaga pagamento
            LEFT JOIN FETCH pagamento.compraParcelada compra
            LEFT JOIN FETCH compra.cartao
            WHERE lancamento.situacao = br.com.prismaapi.enums.SituacaoLancamento.PAGO
              AND lancamento.cartao IS NULL
              AND lancamento.data BETWEEN :inicio AND :fim
            """)
    List<Lancamento> buscarPagosForaDoCartaoEntre(@Param("inicio") LocalDate inicio,
                                                  @Param("fim") LocalDate fim);

    @Query("""
            SELECT lancamento
            FROM Lancamento lancamento
            JOIN FETCH lancamento.cartao
            JOIN FETCH lancamento.contaPagamentoFatura
            WHERE lancamento.dataPagamentoFatura BETWEEN :inicio AND :fim
            """)
    List<Lancamento> buscarPagosNaFaturaEntre(@Param("inicio") LocalDate inicio,
                                              @Param("fim") LocalDate fim);

    @Query("""
            SELECT lancamento
            FROM Lancamento lancamento
            LEFT JOIN FETCH lancamento.conta
            LEFT JOIN FETCH lancamento.cartao
            LEFT JOIN FETCH lancamento.contaDestino
            WHERE lancamento.data BETWEEN :inicio AND :fim
            """)
    List<Lancamento> buscarComOrigemEntre(@Param("inicio") LocalDate inicio,
                                          @Param("fim") LocalDate fim);

    @Query("""
            SELECT new br.com.prismaapi.model.dto.recorrente.projection.CobrancaRecorrenteProjecao(
                       lancamento.recorrente.id,
                       lancamento.data,
                       lancamento.valor)
            FROM Lancamento lancamento
            WHERE lancamento.recorrente.id IN :idsRecorrentes
              AND lancamento.data BETWEEN :inicio AND :fim
            ORDER BY lancamento.data ASC, lancamento.dataCriacao ASC
            """)
    List<CobrancaRecorrenteProjecao> buscarCobrancasDasRecorrentes(@Param("idsRecorrentes") Collection<UUID> idsRecorrentes,
                                                                   @Param("inicio") LocalDate inicio,
                                                                   @Param("fim") LocalDate fim);

    @Query("""
            SELECT new br.com.prismaapi.model.dto.recorrente.projection.CobrancaSemRecorrenteProjecao(
                       lancamento.descricao,
                       lancamento.tipo,
                       lancamento.data,
                       lancamento.valor)
            FROM Lancamento lancamento
            WHERE lancamento.recorrente IS NULL
              AND lancamento.tipo <> br.com.prismaapi.enums.TipoLancamento.TRANSFERENCIA
              AND LOWER(TRIM(lancamento.descricao)) IN :descricoes
              AND lancamento.data BETWEEN :inicio AND :fim
            ORDER BY lancamento.data ASC, lancamento.dataCriacao ASC
            """)
    List<CobrancaSemRecorrenteProjecao> buscarCobrancasSemRecorrente(@Param("descricoes") Collection<String> descricoes,
                                                                     @Param("inicio") LocalDate inicio,
                                                                     @Param("fim") LocalDate fim);
}
