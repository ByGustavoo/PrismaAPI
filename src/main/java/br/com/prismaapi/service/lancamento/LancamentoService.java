package br.com.prismaapi.service.lancamento;

import br.com.prismaapi.config.cache.LimparCachesDeLancamento;
import br.com.prismaapi.enums.DirecaoOrdenacao;
import br.com.prismaapi.enums.FormaLancamento;
import br.com.prismaapi.enums.Frequencia;
import br.com.prismaapi.enums.OrdenacaoLancamento;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.enums.TipoCategoria;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.exceptions.*;
import br.com.prismaapi.model.dto.lancamento.FiltroLancamentoDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoDTO;
import br.com.prismaapi.model.dto.lancamento.OrigemLancamento;
import br.com.prismaapi.model.dto.lancamento.PaginaLancamentosDTO;
import br.com.prismaapi.model.dto.lancamento.SalvarLancamentoDTO;
import br.com.prismaapi.model.dto.lancamento.VinculosLancamento;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.conta.Conta;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.mapper.lancamento.LancamentoMapper;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.lancamento.LancamentoSpecification;
import br.com.prismaapi.service.categoria.CategoriaService;
import br.com.prismaapi.service.recorrente.RecorrenteService;
import br.com.prismaapi.util.PeriodoUtil;
import br.com.prismaapi.util.SaldoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LancamentoService {

    private final ContaRepository contaRepository;
    private final CartaoRepository cartaoRepository;
    private final LancamentoMapper lancamentoMapper;
    private final CategoriaService categoriaService;
    private final RecorrenteService recorrenteService;
    private final LancamentoRepository lancamentoRepository;

    @Cacheable("lancamentos")
    @Transactional(readOnly = true)
    public PaginaLancamentosDTO listar(FiltroLancamentoDTO filtro) {
        log.info("Listando os lançamentos... - Filtro: {}", filtro);
        validar(filtro);

        var especificacao = LancamentoSpecification.filtrar(filtro);
        var pagina = lancamentoRepository.findAll(especificacao, PageRequest.of(filtro.pagina(), filtro.tamanho(), ordenar(filtro)));

        return new PaginaLancamentosDTO(
                pagina.getContent().stream().map(lancamentoMapper::toDTO).toList(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages(),
                lancamentoRepository.somarResultado(especificacao));
    }

    @Transactional(readOnly = true)
    public LancamentoDTO buscarPorId(UUID id) {
        log.info("Buscando o lançamento... - ID: [{}]", id);
        return lancamentoMapper.toDTO(buscar(id));
    }

    @Transactional
    @LimparCachesDeLancamento
    public LancamentoDTO salvar(SalvarLancamentoDTO salvarLancamentoDTO) {
        log.info("Salvando o lançamento... - Descrição: {} - Tipo: {}", salvarLancamentoDTO.descricao(), salvarLancamentoDTO.tipo());
        contaRepository.travarSaldos();

        validarData(salvarLancamentoDTO);

        var lancamento = lancamentoMapper.toEntity(salvarLancamentoDTO, vinculos(salvarLancamentoDTO));
        movimentarSaldos(lancamento, BigDecimal.ONE);

        lancamentoRepository.save(lancamento);
        repetir(lancamento, salvarLancamentoDTO.repeticao());

        return lancamentoMapper.toDTO(lancamento);
    }

    @Transactional
    @LimparCachesDeLancamento
    public LancamentoDTO atualizar(UUID id, SalvarLancamentoDTO salvarLancamentoDTO) {
        log.info("Atualizando o lançamento... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var lancamento = buscar(id);

        recusarLancamentoGerado(lancamento);
        movimentarSaldos(lancamento, BigDecimal.ONE.negate());
        validarData(salvarLancamentoDTO);

        lancamentoMapper.updateEntity(salvarLancamentoDTO, vinculos(salvarLancamentoDTO), lancamento);
        limparPagamentoDeFaturaForaDoCartao(lancamento);
        movimentarSaldos(lancamento, BigDecimal.ONE);
        repetir(lancamento, salvarLancamentoDTO.repeticao());

        return lancamentoMapper.toDTO(lancamento);
    }

    @Transactional
    @LimparCachesDeLancamento
    public void deletar(UUID id) {
        log.info("Deletando o lançamento... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var lancamento = buscar(id);

        recusarLancamentoGerado(lancamento);
        movimentarSaldos(lancamento, BigDecimal.ONE.negate());
        lancamentoRepository.delete(lancamento);
    }

    private void repetir(Lancamento lancamento, Frequencia repeticao) {
        if (repeticao == null || lancamento.getRecorrente() != null) return;

        if (lancamento.getTipo() == TipoLancamento.TRANSFERENCIA) {
            log.error("Uma transferência não pode se repetir!");
            throw new RequisicaoInvalidaException("Uma transferência não pode se repetir!");
        }

        recorrenteService.repetir(lancamento, repeticao);
    }

    private Lancamento buscar(UUID id) {
        return lancamentoRepository.buscarCompleto(id)
                .orElseThrow(() -> {
                    log.warn("Lançamento não encontrado! - ID: [{}]", id);
                    return new LancamentoNaoEncontradoException("Lançamento não encontrado!");
                });
    }

    private VinculosLancamento vinculos(SalvarLancamentoDTO salvarLancamentoDTO) {
        var origem = buscarOrigem(salvarLancamentoDTO.idOrigem(), salvarLancamentoDTO.tipo());
        var transferencia = salvarLancamentoDTO.tipo() == TipoLancamento.TRANSFERENCIA;
        var contaDestino = transferencia ? buscarContaDestino(salvarLancamentoDTO.idContaDestino(), origem.conta()) : null;
        var categoria = transferencia ? null : categoriaService.buscarDoTipo(salvarLancamentoDTO.idCategoria(), TipoCategoria.valueOf(salvarLancamentoDTO.tipo().name()));

        validarForma(origem.cartao() != null, salvarLancamentoDTO.forma());

        return VinculosLancamento.de(origem, categoria, contaDestino);
    }

    private OrigemLancamento buscarOrigem(UUID idOrigem, TipoLancamento tipo) {
        var conta = contaRepository.findById(idOrigem);

        if (conta.isPresent()) return new OrigemLancamento(conta.get(), null);

        var cartao = cartaoRepository.findById(idOrigem)
                .orElseThrow(() -> {
                    log.error("A conta informada não existe!");
                    return new OrigemInexistenteException("A conta informada não existe!");
                });

        validarCartaoDeOrigem(cartao, tipo);

        return new OrigemLancamento(null, cartao);
    }

    private Conta buscarContaDestino(UUID idContaDestino, Conta origem) {
        var contaDestino = Optional.ofNullable(idContaDestino)
                .flatMap(contaRepository::findById)
                .orElseThrow(() -> {
                    log.error("A conta de destino informada não existe!");
                    return new ContaDestinoInexistenteException("A conta de destino informada não existe!");
                });

        validarTransferencia(origem, contaDestino);

        return contaDestino;
    }

    private void validarCartaoDeOrigem(Cartao cartao, TipoLancamento tipo) {
        if (cartao.getTipo() == TipoCartao.DEBITO) {
            log.error("O cartão de débito não é origem de lançamento: escolha a conta que ele movimenta!");
            throw new OrigemCartaoDeDebitoException("O cartão de débito não é origem de lançamento: escolha a conta que ele movimenta!");
        }

        if (tipo == TipoLancamento.RECEITA && cartao.getTipo() == TipoCartao.CREDITO) {
            log.error("Uma receita só entra em conta ou em cartão de vale!");
            throw new OrigemDeReceitaInvalidaException("Uma receita só entra em conta ou em cartão de vale!");
        }
    }

    private void validarTransferencia(Conta origem, Conta contaDestino) {
        if (origem == null) {
            log.error("A transferência precisa sair de uma conta!");
            throw new OrigemTransferenciaInvalidaException("A transferência precisa sair de uma conta!");
        }

        if (contaDestino.getId().equals(origem.getId())) {
            log.error("A conta de destino precisa ser diferente da origem!");
            throw new ContaDestinoIgualOrigemException("A conta de destino precisa ser diferente da origem!");
        }
    }

    private void limparPagamentoDeFaturaForaDoCartao(Lancamento lancamento) {
        if (lancamento.getCartao() != null && lancamento.getTipo() == TipoLancamento.DESPESA) return;

        lancamento.setDataPagamentoFatura(null);
        lancamento.setContaPagamentoFatura(null);
    }

    private void movimentarSaldos(Lancamento lancamento, BigDecimal sentido) {
        var valor = lancamento.getValor().multiply(sentido);

        SaldoUtil.movimentar(lancamento.getContaPagamentoFatura(), valor.negate());

        if (lancamento.getSituacao() == SituacaoLancamento.PAGO) {
            movimentarPago(lancamento, valor);
        }
    }

    private void movimentarPago(Lancamento lancamento, BigDecimal valor) {
        switch (lancamento.getTipo()) {
            case RECEITA -> {
                SaldoUtil.movimentar(lancamento.getConta(), valor);
                SaldoUtil.movimentarVale(lancamento.getCartao(), valor);
            }
            case DESPESA -> {
                SaldoUtil.movimentar(lancamento.getConta(), valor.negate());
                SaldoUtil.movimentarVale(lancamento.getCartao(), valor.negate());
            }
            case TRANSFERENCIA -> {
                SaldoUtil.movimentar(lancamento.getConta(), valor.negate());
                SaldoUtil.movimentar(lancamento.getContaDestino(), valor);
            }
        }
    }

    private void recusarLancamentoGerado(Lancamento lancamento) {
        if (lancamento.getParcelaPaga() != null) {
            log.error("Este lançamento foi gerado pelo pagamento de uma parcela: desfaça o pagamento na compra parcelada para alterá-lo!");
            throw new LancamentoDePagamentoDeParcelaException("Este lançamento foi gerado pelo pagamento de uma parcela: desfaça o pagamento na compra parcelada para alterá-lo!");
        }

        if (lancamento.getMovimentacaoInvestimento() != null) {
            log.error("Este lançamento foi gerado por um aporte ou resgate de investimento e não pode ser alterado aqui!");
            throw new LancamentoDeMovimentacaoDeInvestimentoException("Este lançamento foi gerado por um aporte ou resgate de investimento e não pode ser alterado aqui!");
        }
    }

    private void validarForma(boolean noCartao, FormaLancamento forma) {
        if (noCartao && forma != FormaLancamento.CARTAO_CREDITO) {
            log.error("Um lançamento no cartão precisa ter a forma de pagamento cartão!");
            throw new FormaIncompativelComOrigemException("Um lançamento no cartão precisa ter a forma de pagamento cartão!");
        }

        if (!noCartao && forma == FormaLancamento.CARTAO_CREDITO) {
            log.error("Um lançamento na conta não pode ter a forma de pagamento cartão de crédito!");
            throw new FormaIncompativelComOrigemException("Um lançamento na conta não pode ter a forma de pagamento cartão de crédito!");
        }
    }

    private void validarData(SalvarLancamentoDTO salvarLancamentoDTO) {
        PeriodoUtil.validarAno(salvarLancamentoDTO.data().getYear());

        if (salvarLancamentoDTO.situacao() == SituacaoLancamento.PAGO && salvarLancamentoDTO.data().isAfter(LocalDate.now())) {
            log.error("Um lançamento com data futura não pode estar concluído: marque como agendado ou pendente!");
            throw new LancamentoFuturoConcluidoException("Um lançamento com data futura não pode estar concluído: marque como agendado ou pendente!");
        }
    }

    private void validar(FiltroLancamentoDTO filtro) {
        PeriodoUtil.validar(filtro.dataInicial(), filtro.dataFinal());

        if (filtro.pagina() < 0) {
            log.warn("A página informada é inválida! - Página: {}", filtro.pagina());
            throw new RequisicaoInvalidaException("A página precisa ser zero ou maior!");
        }

        if (filtro.tamanho() < 1 || filtro.tamanho() > 100) {
            log.warn("O tamanho de página informado é inválido! - Tamanho: {}", filtro.tamanho());
            throw new RequisicaoInvalidaException("O tamanho da página precisa ficar entre 1 e 100!");
        }

        if ((long) filtro.pagina() * filtro.tamanho() > Integer.MAX_VALUE) {
            log.warn("A página informada vai além do limite! - Página: {}", filtro.pagina());
            throw new RequisicaoInvalidaException("A página informada vai além do limite!");
        }
    }

    private Sort ordenar(FiltroLancamentoDTO filtro) {
        var direcao = filtro.direcao() == DirecaoOrdenacao.ASC ? Sort.Direction.ASC : Sort.Direction.DESC;
        var maisRecentes = Sort.by(Sort.Order.desc("data"), Sort.Order.desc("dataCriacao"));

        var principal = switch (filtro.ordenacao() == null ? OrdenacaoLancamento.DATA : filtro.ordenacao()) {
            case DATA -> Sort.by(new Sort.Order(direcao, "data"), new Sort.Order(direcao, "dataCriacao"));
            case DESCRICAO -> Sort.by(new Sort.Order(direcao, "descricao").ignoreCase()).and(maisRecentes);
            case VALOR -> Sort.by(new Sort.Order(direcao, "valor")).and(maisRecentes);
        };

        return principal.and(Sort.by(Sort.Order.asc("id")));
    }
}