package br.com.prismaapi.service.investimento;

import br.com.prismaapi.config.cache.LimparCachesDeInvestimento;
import br.com.prismaapi.enums.ClasseAtivo;
import br.com.prismaapi.enums.MesDoAno;
import br.com.prismaapi.enums.TipoMovimentacaoInvestimento;
import br.com.prismaapi.exceptions.CadastroDeAcaoPorValorException;
import br.com.prismaapi.exceptions.ContaVinculadaInexistenteException;
import br.com.prismaapi.exceptions.DataAnteriorAUltimaAtualizacaoException;
import br.com.prismaapi.exceptions.InvestimentoNaoEncontradoException;
import br.com.prismaapi.exceptions.MovimentacaoIncompativelComInvestimentoException;
import br.com.prismaapi.exceptions.ResgateMaiorQueSaldoException;
import br.com.prismaapi.exceptions.TaxasMaioresQueVendaException;
import br.com.prismaapi.exceptions.TrocaDeClasseDeAcaoException;
import br.com.prismaapi.exceptions.VendaMaiorQueQuantidadeException;
import br.com.prismaapi.model.dto.dashboard.variacao.VariacaoResponseDTO;
import br.com.prismaapi.model.dto.investimento.AcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.AlocacaoResponseDTO;
import br.com.prismaapi.model.dto.investimento.AporteInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.AtualizarInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.CarteiraResponseDTO;
import br.com.prismaapi.model.dto.investimento.CompraAcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.CotacaoAcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.ExtratoInvestimentoResponseDTO;
import br.com.prismaapi.model.dto.investimento.InvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.InvestimentoResponseDTO;
import br.com.prismaapi.model.dto.investimento.MovimentacaoInvestimentoResponseDTO;
import br.com.prismaapi.model.dto.investimento.PontoEvolucaoResponseDTO;
import br.com.prismaapi.model.dto.investimento.PosicaoNaSerie;
import br.com.prismaapi.model.dto.investimento.PosicaoResponseDTO;
import br.com.prismaapi.model.dto.investimento.ReservaEmergenciaResponseDTO;
import br.com.prismaapi.model.dto.investimento.ResgateInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.SaldoInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.VendaAcaoRequestDTO;
import br.com.prismaapi.model.entity.conta.Conta;
import br.com.prismaapi.model.entity.investimento.Investimento;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.movimentacaoinvestimento.MovimentacaoInvestimento;
import br.com.prismaapi.model.mapper.investimento.InvestimentoMapper;
import br.com.prismaapi.model.mapper.lancamento.LancamentoMapper;
import br.com.prismaapi.model.mapper.movimentacaoinvestimento.MovimentacaoInvestimentoMapper;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.investimento.InvestimentoRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.movimentacaoinvestimento.MovimentacaoInvestimentoRepository;
import br.com.prismaapi.util.SaldoUtil;
import br.com.prismaapi.util.TextoUtil;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvestimentoService {

    private final ContaRepository contaRepository;
    private final LancamentoMapper lancamentoMapper;
    private final InvestimentoMapper investimentoMapper;
    private final LancamentoRepository lancamentoRepository;
    private final InvestimentoRepository investimentoRepository;
    private final MovimentacaoInvestimentoMapper movimentacaoInvestimentoMapper;
    private final MovimentacaoInvestimentoRepository movimentacaoInvestimentoRepository;
    private static final Comparator<Investimento> MAIOR_VALOR_PRIMEIRO = Comparator.comparing(Investimento::getValorAtual, Comparator.reverseOrder()).thenComparing(Investimento::getNome, TextoUtil.ORDEM_ALFABETICA);
    private static final Comparator<MovimentacaoInvestimento> ORDEM_DA_SERIE = Comparator.comparing(MovimentacaoInvestimento::getData).thenComparing(MovimentacaoInvestimento::getDataCriacao).thenComparing(MovimentacaoInvestimento::getTipo);

    @Cacheable("investimentos")
    @Transactional(readOnly = true)
    public CarteiraResponseDTO resumirCarteira() {
        log.info("Resumindo a carteira de investimentos...");
        var hoje = LocalDate.now();
        var investimentos = investimentoRepository.findAll();
        var series = seriesPorInvestimento(hoje);

        var aportado = somar(investimentos, Investimento::getAportado);
        var valorAtual = somar(investimentos, Investimento::getValorAtual);
        var rendimento = valorAtual.subtract(aportado);

        var historico = pontosDaCarteira(series.values(), janela(primeiraData(series.values(), hoje), hoje), hoje);
        var valorDoMesAnterior = historico.get(historico.size() - 2).valor();

        return new CarteiraResponseDTO(
                aportado,
                valorAtual,
                rendimento,
                ValorUtil.fracao(rendimento, aportado),
                VariacaoResponseDTO.entre(valorAtual, valorDoMesAnterior),
                reserva(investimentos),
                alocacao(investimentos, valorAtual),
                historico,
                posicoes(investimentos, valorAtual));
    }

    @Transactional(readOnly = true)
    public List<PontoEvolucaoResponseDTO> evolucaoNosMeses(List<YearMonth> meses) {
        var fim = meses.stream().map(YearMonth::atEndOfMonth).max(Comparator.naturalOrder()).orElseGet(LocalDate::now);
        return pontosDaCarteira(seriesPorInvestimento(fim).values(), meses, LocalDate.now());
    }

    @Cacheable("investimentos")
    @Transactional(readOnly = true)
    public ExtratoInvestimentoResponseDTO buscarExtrato(UUID id) {
        log.info("Buscando o extrato do investimento... - ID: [{}]", id);
        var hoje = LocalDate.now();
        var investimento = buscar(id);
        var serie = serie(movimentacaoInvestimentoRepository.findByInvestimentoId(id));
        var valorDaCarteira = ValorUtil.dinheiro(investimentoRepository.resumirCarteira().valorAtual());
        var aportes = aportes(serie);

        return new ExtratoInvestimentoResponseDTO(
                posicao(investimento, valorDaCarteira),
                aportes.size(),
                aportes.isEmpty() ? null : aportes.getLast().data(),
                serie.reversed(),
                evolucao(serie, hoje));
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoResponseDTO salvar(InvestimentoRequestDTO investimentoRequestDTO) {
        log.info("Salvando o investimento... - Nome: {}", investimentoRequestDTO.nome());
        contaRepository.travarSaldos();

        recusarAcaoPorValor(investimentoRequestDTO);

        var investimento = investimentoRepository.save(investimentoMapper.toEntity(investimentoRequestDTO));
        var conta = buscarConta(investimentoRequestDTO.idConta());

        return atualizarPosicao(investimento, movimentacoesDoCadastro(investimento, investimentoRequestDTO, conta));
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoResponseDTO salvarAcao(AcaoRequestDTO acaoRequestDTO) {
        log.info("Salvando a ação... - Código: {}", acaoRequestDTO.codigo());
        contaRepository.travarSaldos();

        var investimento = investimentoRepository.save(investimentoMapper.toEntity(acaoRequestDTO));
        var conta = buscarConta(acaoRequestDTO.idConta());

        return atualizarPosicao(investimento, movimentacoesDaAcao(investimento, acaoRequestDTO, conta));
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoResponseDTO atualizar(UUID id, AtualizarInvestimentoRequestDTO atualizarInvestimentoRequestDTO) {
        log.info("Atualizando o investimento... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarClasse(investimento, atualizarInvestimentoRequestDTO.classeAtivo());

        investimentoMapper.updateEntity(atualizarInvestimentoRequestDTO, investimento);

        if (investimento.getClasseAtivo() != ClasseAtivo.ACOES || investimento.getQuantidade() != null) return paraDTO(investimento);

        return converterParaQuantidade(investimento, atualizarInvestimentoRequestDTO.quantidade());
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoResponseDTO salvarAporte(UUID id, AporteInvestimentoRequestDTO aporteInvestimentoRequestDTO) {
        log.info("Salvando o aporte do investimento... - ID: [{}] - Data: {}", id, aporteInvestimentoRequestDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorValor(investimento);
        validarData(investimento, aporteInvestimentoRequestDTO.data(), "do aporte");
        var conta = buscarConta(aporteInvestimentoRequestDTO.idConta());

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(aporteInvestimentoRequestDTO), conta);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoResponseDTO salvarResgate(UUID id, ResgateInvestimentoRequestDTO resgateInvestimentoRequestDTO) {
        log.info("Salvando o resgate do investimento... - ID: [{}] - Data: {}", id, resgateInvestimentoRequestDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorValor(investimento);
        validarData(investimento, resgateInvestimentoRequestDTO.data(), "do resgate");
        validarResgate(investimento, resgateInvestimentoRequestDTO.valor());
        var conta = buscarConta(resgateInvestimentoRequestDTO.idConta());

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(resgateInvestimentoRequestDTO), conta);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoResponseDTO salvarSaldo(UUID id, SaldoInvestimentoRequestDTO saldoInvestimentoRequestDTO) {
        log.info("Salvando o saldo do investimento... - ID: [{}] - Data: {}", id, saldoInvestimentoRequestDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorValor(investimento);
        validarData(investimento, saldoInvestimentoRequestDTO.data(), "do saldo");

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(saldoInvestimentoRequestDTO), null);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoResponseDTO salvarCompra(UUID id, CompraAcaoRequestDTO compraAcaoRequestDTO) {
        log.info("Salvando a compra de ações... - ID: [{}] - Data: {}", id, compraAcaoRequestDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorQuantidade(investimento);
        validarData(investimento, compraAcaoRequestDTO.data(), "da compra");
        var conta = buscarConta(compraAcaoRequestDTO.idConta());
        var custo = custoDaCompra(compraAcaoRequestDTO.quantidade(), compraAcaoRequestDTO.precoUnitario(), compraAcaoRequestDTO.taxas());

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(compraAcaoRequestDTO, custo), conta);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoResponseDTO salvarVenda(UUID id, VendaAcaoRequestDTO vendaAcaoRequestDTO) {
        log.info("Salvando a venda de ações... - ID: [{}] - Data: {}", id, vendaAcaoRequestDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorQuantidade(investimento);
        validarData(investimento, vendaAcaoRequestDTO.data(), "da venda");
        validarVenda(investimento, vendaAcaoRequestDTO.quantidade());
        var conta = buscarConta(vendaAcaoRequestDTO.idConta());
        var valor = valorDaVenda(vendaAcaoRequestDTO.quantidade(), vendaAcaoRequestDTO.precoUnitario(), vendaAcaoRequestDTO.taxas());

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(vendaAcaoRequestDTO, valor), conta);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoResponseDTO salvarCotacao(UUID id, CotacaoAcaoRequestDTO cotacaoAcaoRequestDTO) {
        log.info("Salvando a cotação da ação... - ID: [{}] - Data: {}", id, cotacaoAcaoRequestDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorQuantidade(investimento);
        validarData(investimento, cotacaoAcaoRequestDTO.data(), "da cotação");
        var saldo = ValorUtil.dinheiro(investimento.getQuantidade().multiply(cotacaoAcaoRequestDTO.cotacao()));

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(cotacaoAcaoRequestDTO, saldo), null);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public void deletar(UUID id) {
        log.info("Deletando o investimento... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        var lancamentos = lancamentoRepository.findByMovimentacaoInvestimentoInvestimentoId(id);

        lancamentos.forEach(this::desfazerNaConta);
        lancamentoRepository.deleteAllInBatch(lancamentos);

        investimentoRepository.delete(investimento);
    }

    private Investimento buscar(UUID id) {
        return investimentoRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Investimento não encontrado! - ID: [{}]", id);
                    return new InvestimentoNaoEncontradoException("Investimento não encontrado!");
                });
    }

    private Conta buscarConta(UUID idConta) {
        if (idConta == null) return null;

        return contaRepository.findById(idConta)
                .orElseThrow(() -> {
                    log.error("A conta informada não existe!");
                    return new ContaVinculadaInexistenteException("A conta informada não existe!");
                });
    }

    private List<MovimentacaoInvestimento> movimentacoesDoCadastro(Investimento investimento, InvestimentoRequestDTO investimentoRequestDTO, Conta conta) {
        var movimentacoes = new ArrayList<MovimentacaoInvestimento>();
        movimentacoes.add(movimentar(investimento, movimentacaoInvestimentoMapper.toAplicacaoInicial(investimentoRequestDTO), conta));

        if (investimentoRequestDTO.valorAtual().compareTo(investimentoRequestDTO.aportado()) != 0) {
            movimentacoes.add(movimentar(investimento, movimentacaoInvestimentoMapper.toSaldoDoCadastro(investimentoRequestDTO, LocalDate.now()), null));
        }

        return movimentacoes;
    }

    private List<MovimentacaoInvestimento> movimentacoesDaAcao(Investimento investimento, AcaoRequestDTO acaoRequestDTO, Conta conta) {
        var custo = custoDaCompra(acaoRequestDTO.quantidade(), acaoRequestDTO.precoUnitario(), acaoRequestDTO.taxas());
        var movimentacoes = new ArrayList<MovimentacaoInvestimento>();
        movimentacoes.add(movimentar(investimento, movimentacaoInvestimentoMapper.toPrimeiraCompra(acaoRequestDTO, custo), conta));

        if (acaoRequestDTO.cotacao() != null && acaoRequestDTO.cotacao().compareTo(acaoRequestDTO.precoUnitario()) != 0) {
            var saldo = ValorUtil.dinheiro(acaoRequestDTO.quantidade().multiply(acaoRequestDTO.cotacao()));
            movimentacoes.add(movimentar(investimento, movimentacaoInvestimentoMapper.toCotacaoDoCadastro(acaoRequestDTO, saldo, LocalDate.now()), null));
        }

        return movimentacoes;
    }

    private InvestimentoResponseDTO converterParaQuantidade(Investimento investimento, BigDecimal quantidade) {
        var saldo = investimento.getValorAtual();
        var cotacao = saldo.divide(quantidade, 2, RoundingMode.HALF_UP);

        movimentar(investimento, movimentacaoInvestimentoMapper.toPosicaoInformada(quantidade, saldo, cotacao, LocalDate.now()), null);

        return atualizarPosicao(investimento);
    }

    private MovimentacaoInvestimento movimentar(Investimento investimento, MovimentacaoInvestimento movimentacao, Conta conta) {
        movimentacaoInvestimentoMapper.vincular(investimento, conta, movimentacao);

        var salva = movimentacaoInvestimentoRepository.saveAndFlush(movimentacao);

        if (conta != null) {
            transferirComAConta(investimento, salva, conta);
        }

        return salva;
    }

    private void transferirComAConta(Investimento investimento, MovimentacaoInvestimento movimentacao, Conta conta) {
        var resgate = movimentacao.getTipo() == TipoMovimentacaoInvestimento.RESGATE;
        var descricao = descricaoDaTransferencia(investimento, movimentacao, resgate);

        var lancamento = resgate
                ? lancamentoMapper.toTransferenciaDeInvestimento(movimentacao, descricao, null, conta)
                : lancamentoMapper.toTransferenciaDeInvestimento(movimentacao, descricao, conta, null);

        SaldoUtil.movimentar(conta, resgate ? movimentacao.getValor() : movimentacao.getValor().negate());
        lancamentoRepository.save(lancamento);
    }

    private InvestimentoResponseDTO atualizarPosicao(Investimento investimento) {
        return atualizarPosicao(investimento, movimentacaoInvestimentoRepository.findByInvestimentoId(investimento.getId()));
    }

    private InvestimentoResponseDTO atualizarPosicao(Investimento investimento, List<MovimentacaoInvestimento> movimentacoes) {
        var serie = serie(movimentacoes);

        investimentoMapper.atualizarPosicao(serie.getFirst(), serie.getLast(), cotacaoAtual(serie), investimento);

        return paraDTO(investimento);
    }

    private InvestimentoResponseDTO paraDTO(Investimento investimento) {
        return investimentoMapper.toDTO(investimento, precoMedio(investimento));
    }

    private Map<UUID, List<MovimentacaoInvestimentoResponseDTO>> seriesPorInvestimento(LocalDate fim) {
        return movimentacaoInvestimentoRepository.buscarComContaAte(fim)
                .stream()
                .collect(Collectors.groupingBy(
                        movimentacao -> movimentacao.getInvestimento().getId(),
                        Collectors.collectingAndThen(Collectors.toList(), this::serie)));
    }

    private List<MovimentacaoInvestimentoResponseDTO> serie(List<MovimentacaoInvestimento> movimentacoes) {
        var posicao = PosicaoNaSerie.inicial();
        var serie = new ArrayList<MovimentacaoInvestimentoResponseDTO>();

        for (var movimentacao : movimentacoes.stream().sorted(ORDEM_DA_SERIE).toList()) {
            var saldoAnterior = posicao.saldo();
            posicao = aplicar(posicao, movimentacao);

            var valorExibido = ValorUtil.dinheiro(valorExibido(movimentacao, posicao.saldo(), saldoAnterior));
            serie.add(movimentacaoInvestimentoMapper.toDTO(movimentacao, valorExibido, posicao.saldo(), posicao.aportado(), posicao.quantidade()));
        }

        return serie;
    }

    private PosicaoNaSerie aplicar(PosicaoNaSerie posicao, MovimentacaoInvestimento movimentacao) {
        return switch (movimentacao.getTipo()) {
            case APORTE -> aplicarAporte(posicao, movimentacao);
            case RESGATE -> aplicarResgate(posicao, movimentacao);
            case RENDIMENTO -> aplicarRendimento(posicao, movimentacao);
        };
    }

    private PosicaoNaSerie aplicarAporte(PosicaoNaSerie posicao, MovimentacaoInvestimento aporte) {
        var aportado = ValorUtil.dinheiro(posicao.aportado().add(aporte.getValor()));

        if (aporte.getQuantidade() == null) {
            return new PosicaoNaSerie(ValorUtil.dinheiro(posicao.saldo().add(aporte.getValor())), aportado, posicao.quantidade());
        }

        var quantidade = Objects.requireNonNullElse(posicao.quantidade(), BigDecimal.ZERO).add(aporte.getQuantidade());

        return new PosicaoNaSerie(ValorUtil.dinheiro(quantidade.multiply(aporte.getPrecoUnitario())), aportado, quantidade);
    }

    private PosicaoNaSerie aplicarResgate(PosicaoNaSerie posicao, MovimentacaoInvestimento resgate) {
        if (resgate.getQuantidade() == null || posicao.quantidade() == null) {
            var aportado = aportadoDepoisDoResgate(posicao.aportado(), posicao.saldo(), resgate.getValor());
            return new PosicaoNaSerie(ValorUtil.dinheiro(posicao.saldo().subtract(resgate.getValor())), aportado, posicao.quantidade());
        }

        var restante = posicao.quantidade().subtract(resgate.getQuantidade());
        var aportado = aportadoDepoisDaVenda(posicao.aportado(), posicao.quantidade(), restante);

        return new PosicaoNaSerie(ValorUtil.dinheiro(restante.multiply(resgate.getPrecoUnitario())), aportado, restante);
    }

    private PosicaoNaSerie aplicarRendimento(PosicaoNaSerie posicao, MovimentacaoInvestimento rendimento) {
        var quantidade = rendimento.getQuantidade() != null ? rendimento.getQuantidade() : posicao.quantidade();
        return new PosicaoNaSerie(ValorUtil.dinheiro(rendimento.getSaldoInformado()), posicao.aportado(), quantidade);
    }

    private BigDecimal valorExibido(MovimentacaoInvestimento movimentacao, BigDecimal saldo, BigDecimal saldoAnterior) {
        return switch (movimentacao.getTipo()) {
            case APORTE -> movimentacao.getValor();
            case RESGATE -> movimentacao.getValor().negate();
            case RENDIMENTO -> saldo.subtract(saldoAnterior);
        };
    }

    private String descricaoDaTransferencia(Investimento investimento, MovimentacaoInvestimento movimentacao, boolean resgate) {
        if (movimentacao.getQuantidade() == null) {
            return (resgate ? "Resgate — " : "Aporte — ") + investimento.getNome();
        }

        return (resgate ? "Venda — " : "Compra — ") + investimento.getCodigo();
    }

    private void desfazerNaConta(Lancamento lancamento) {
        SaldoUtil.movimentar(lancamento.getConta(), lancamento.getValor());
        SaldoUtil.movimentar(lancamento.getContaDestino(), lancamento.getValor().negate());
    }

    private List<MovimentacaoInvestimentoResponseDTO> aportes(List<MovimentacaoInvestimentoResponseDTO> serie) {
        return serie.stream()
                .filter(movimentacao -> movimentacao.tipo() == TipoMovimentacaoInvestimento.APORTE)
                .toList();
    }

    private List<PontoEvolucaoResponseDTO> evolucao(List<MovimentacaoInvestimentoResponseDTO> serie, LocalDate hoje) {
        return janela(serie.getFirst().data(), hoje)
                .stream()
                .map(mes -> ponto(List.of(serie), mes, hoje))
                .toList();
    }

    private LocalDate primeiraData(Collection<List<MovimentacaoInvestimentoResponseDTO>> series, LocalDate hoje) {
        return series.stream()
                .map(serie -> serie.getFirst().data())
                .min(Comparator.naturalOrder())
                .orElse(hoje);
    }

    private BigDecimal cotacaoAtual(List<MovimentacaoInvestimentoResponseDTO> serie) {
        return serie.reversed()
                .stream()
                .map(MovimentacaoInvestimentoResponseDTO::precoUnitario)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private BigDecimal precoMedio(Investimento investimento) {
        if (investimento.getQuantidade() == null || investimento.getQuantidade().signum() <= 0) return null;

        return investimento.getAportado().divide(investimento.getQuantidade(), 2, RoundingMode.HALF_UP);
    }

    private List<PontoEvolucaoResponseDTO> pontosDaCarteira(Collection<List<MovimentacaoInvestimentoResponseDTO>> series, List<YearMonth> meses, LocalDate hoje) {
        return meses.stream()
                .map(mes -> ponto(series, mes, hoje))
                .toList();
    }

    private PontoEvolucaoResponseDTO ponto(Collection<List<MovimentacaoInvestimentoResponseDTO>> series, YearMonth mes, LocalDate hoje) {
        var fechamento = mes.equals(YearMonth.from(hoje)) ? hoje : mes.atEndOfMonth();
        var aportado = BigDecimal.ZERO;
        var valor = BigDecimal.ZERO;

        for (var serie : series) {
            var ultima = serie.stream()
                    .filter(movimentacao -> !movimentacao.data().isAfter(fechamento))
                    .reduce((anterior, seguinte) -> seguinte);

            if (ultima.isPresent()) {
                aportado = aportado.add(ultima.get().aportadoApos());
                valor = valor.add(ultima.get().saldoApos());
            }
        }

        return new PontoEvolucaoResponseDTO(MesDoAno.rotulo(mes), mes, ValorUtil.dinheiro(aportado), ValorUtil.dinheiro(valor));
    }

    private List<YearMonth> janela(LocalDate primeiraData, LocalDate hoje) {
        var mesAtual = YearMonth.from(hoje);
        var inicio = Stream.of(YearMonth.from(primeiraData), mesAtual.minusMonths(1)).min(Comparator.naturalOrder()).orElseThrow();
        var inicioDaJanela = Stream.of(inicio, mesAtual.minusMonths(11)).max(Comparator.naturalOrder()).orElseThrow();

        return Stream.iterate(inicioDaJanela, mes -> !mes.isAfter(mesAtual), mes -> mes.plusMonths(1)).toList();
    }

    private BigDecimal aportadoDepoisDoResgate(BigDecimal aportado, BigDecimal saldo, BigDecimal resgatado) {
        if (saldo.signum() <= 0 || resgatado.compareTo(saldo) >= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        var parteQueFica = saldo.subtract(resgatado).divide(saldo, 10, RoundingMode.HALF_UP);

        return ValorUtil.dinheiro(aportado.multiply(parteQueFica));
    }

    private BigDecimal aportadoDepoisDaVenda(BigDecimal aportado, BigDecimal quantidade, BigDecimal restante) {
        if (quantidade.signum() <= 0 || restante.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        return aportado.multiply(restante).divide(quantidade, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal custoDaCompra(BigDecimal quantidade, BigDecimal precoUnitario, BigDecimal taxas) {
        return ValorUtil.dinheiro(quantidade.multiply(precoUnitario).add(Objects.requireNonNullElse(taxas, BigDecimal.ZERO)));
    }

    private BigDecimal valorDaVenda(BigDecimal quantidade, BigDecimal precoUnitario, BigDecimal taxas) {
        var valor = ValorUtil.dinheiro(quantidade.multiply(precoUnitario).subtract(Objects.requireNonNullElse(taxas, BigDecimal.ZERO)));

        if (valor.signum() <= 0) {
            log.error("As taxas não podem passar do valor da venda!");
            throw new TaxasMaioresQueVendaException("As taxas não podem passar do valor da venda!");
        }

        return valor;
    }

    private void recusarAcaoPorValor(InvestimentoRequestDTO investimentoRequestDTO) {
        if (investimentoRequestDTO.classeAtivo() == ClasseAtivo.ACOES) {
            log.error("Ações são cadastradas pela quantidade e pelo preço por ação!");
            throw new CadastroDeAcaoPorValorException("Ações são cadastradas pela quantidade e pelo preço por ação!");
        }
    }

    private void validarVenda(Investimento investimento, BigDecimal quantidade) {
        if (quantidade.compareTo(investimento.getQuantidade()) > 0) {
            var quantidadeAtual = investimento.getQuantidade().stripTrailingZeros().toPlainString();
            var limite = investimento.getQuantidade().compareTo(BigDecimal.ONE) == 0 ? "da 1 ação" : "das %s ações".formatted(quantidadeAtual);
            log.error("A venda não pode passar {} que você tem!", limite);
            throw new VendaMaiorQueQuantidadeException("A venda não pode passar %s que você tem!".formatted(limite));
        }
    }

    private void validarPorValor(Investimento investimento) {
        if (investimento.getQuantidade() != null) {
            log.error("Nas ações, registre compras, vendas e cotações!");
            throw new MovimentacaoIncompativelComInvestimentoException("Nas ações, registre compras, vendas e cotações!");
        }
    }

    private void validarPorQuantidade(Investimento investimento) {
        if (investimento.getQuantidade() == null) {
            log.error("Só ações com a quantidade informada registram compras, vendas e cotações!");
            throw new MovimentacaoIncompativelComInvestimentoException("Só ações com a quantidade informada registram compras, vendas e cotações!");
        }
    }

    private void validarClasse(Investimento investimento, ClasseAtivo classeAtivo) {
        var eraAcao = investimento.getClasseAtivo() == ClasseAtivo.ACOES;

        if (eraAcao != (classeAtivo == ClasseAtivo.ACOES)) {
            var mensagem = eraAcao
                    ? "Ações não podem trocar de classe depois do cadastro!"
                    : "Para acompanhar uma ação pela quantidade, cadastre-a como um investimento novo!";
            log.error(mensagem);
            throw new TrocaDeClasseDeAcaoException(mensagem);
        }
    }

    private void validarResgate(Investimento investimento, BigDecimal valor) {
        if (valor.compareTo(investimento.getValorAtual()) > 0) {
            var saldo = String.format(TextoUtil.PT_BR, "%,.2f", investimento.getValorAtual());
            log.error("O resgate não pode ser maior que o saldo do investimento, de R$ {}!", saldo);
            throw new ResgateMaiorQueSaldoException("O resgate não pode ser maior que o saldo do investimento, de R$ %s!".formatted(saldo));
        }
    }

    private void validarData(Investimento investimento, LocalDate data, String movimento) {
        var ultimaAtualizacao = investimento.getDataUltimaMovimentacao();

        if (data.isBefore(ultimaAtualizacao)) {
            var formatada = ultimaAtualizacao.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            log.error("A data {} não pode ser anterior à última atualização, de {}!", movimento, formatada);
            throw new DataAnteriorAUltimaAtualizacaoException("A data %s não pode ser anterior à última atualização, de %s!".formatted(movimento, formatada));
        }
    }

    private ReservaEmergenciaResponseDTO reserva(List<Investimento> investimentos) {
        var reservas = investimentos.stream()
                .filter(investimento -> Boolean.TRUE.equals(investimento.getReservaEmergencia()))
                .toList();

        var aportado = somar(reservas, Investimento::getAportado);
        var valorAtual = somar(reservas, Investimento::getValorAtual);

        return new ReservaEmergenciaResponseDTO(aportado, valorAtual, valorAtual.subtract(aportado), reservas.size());
    }

    private List<AlocacaoResponseDTO> alocacao(List<Investimento> investimentos, BigDecimal valorDaCarteira) {
        return investimentos.stream()
                .collect(Collectors.groupingBy(Investimento::getClasseAtivo, () -> new EnumMap<>(ClasseAtivo.class), Collectors.toList()))
                .entrySet()
                .stream()
                .map(classe -> alocacaoDaClasse(classe.getKey(), classe.getValue(), valorDaCarteira))
                .sorted(Comparator.comparing(AlocacaoResponseDTO::valorAtual, Comparator.reverseOrder()))
                .toList();
    }

    private AlocacaoResponseDTO alocacaoDaClasse(ClasseAtivo classe, List<Investimento> investimentos, BigDecimal valorDaCarteira) {
        var aportado = somar(investimentos, Investimento::getAportado);
        var valorAtual = somar(investimentos, Investimento::getValorAtual);

        return new AlocacaoResponseDTO(
                classe,
                aportado,
                valorAtual,
                valorAtual.subtract(aportado),
                ValorUtil.fracao(valorAtual, valorDaCarteira),
                investimentos.size());
    }

    private List<PosicaoResponseDTO> posicoes(List<Investimento> investimentos, BigDecimal valorDaCarteira) {
        return investimentos.stream()
                .sorted(MAIOR_VALOR_PRIMEIRO)
                .map(investimento -> posicao(investimento, valorDaCarteira))
                .toList();
    }

    private PosicaoResponseDTO posicao(Investimento investimento, BigDecimal valorDaCarteira) {
        var rendimento = investimento.getValorAtual().subtract(investimento.getAportado());

        return new PosicaoResponseDTO(
                paraDTO(investimento),
                rendimento,
                ValorUtil.fracao(rendimento, investimento.getAportado()),
                ValorUtil.fracao(investimento.getValorAtual(), valorDaCarteira));
    }

    private BigDecimal somar(List<Investimento> investimentos, Function<Investimento, BigDecimal> valor) {
        return ValorUtil.somarEmReais(investimentos.stream().map(valor));
    }
}