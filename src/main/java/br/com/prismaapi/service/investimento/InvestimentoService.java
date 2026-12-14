package br.com.prismaapi.service.investimento;

import br.com.prismaapi.config.cache.LimparCachesDeInvestimento;
import br.com.prismaapi.enums.ClasseAtivo;
import br.com.prismaapi.enums.MesDoAno;
import br.com.prismaapi.enums.TipoMovimentacaoInvestimento;
import br.com.prismaapi.exceptions.CadastroDeAcaoPorValorException;
import br.com.prismaapi.exceptions.CodigoDaAcaoObrigatorioException;
import br.com.prismaapi.exceptions.ContaVinculadaInexistenteException;
import br.com.prismaapi.exceptions.DataAnteriorAUltimaAtualizacaoException;
import br.com.prismaapi.exceptions.InvestimentoNaoEncontradoException;
import br.com.prismaapi.exceptions.MovimentacaoIncompativelComInvestimentoException;
import br.com.prismaapi.exceptions.QuantidadeDeAcoesObrigatoriaException;
import br.com.prismaapi.exceptions.ResgateMaiorQueSaldoException;
import br.com.prismaapi.exceptions.TaxasMaioresQueVendaException;
import br.com.prismaapi.exceptions.TrocaDeClasseDeAcaoException;
import br.com.prismaapi.exceptions.VendaMaiorQueQuantidadeException;
import br.com.prismaapi.model.dto.dashboard.variacao.VariacaoDTO;
import br.com.prismaapi.model.dto.investimento.AlocacaoDTO;
import br.com.prismaapi.model.dto.investimento.AtualizarInvestimentoDTO;
import br.com.prismaapi.model.dto.investimento.CarteiraDTO;
import br.com.prismaapi.model.dto.investimento.ExtratoInvestimentoDTO;
import br.com.prismaapi.model.dto.investimento.InvestimentoDTO;
import br.com.prismaapi.model.dto.investimento.MovimentacaoInvestimentoDTO;
import br.com.prismaapi.model.dto.investimento.PontoEvolucaoDTO;
import br.com.prismaapi.model.dto.investimento.PosicaoDTO;
import br.com.prismaapi.model.dto.investimento.PosicaoNaSerie;
import br.com.prismaapi.model.dto.investimento.ReservaEmergenciaDTO;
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
import java.util.Locale;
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
    public CarteiraDTO resumirCarteira() {
        log.info("Resumindo a carteira de investimentos...");
        var hoje = LocalDate.now();
        var investimentos = investimentoRepository.findAll();
        var series = seriesPorInvestimento(hoje);

        var aportado = somar(investimentos, Investimento::getAportado);
        var valorAtual = somar(investimentos, Investimento::getValorAtual);
        var rendimento = valorAtual.subtract(aportado);

        var historico = pontosDaCarteira(series.values(), janela(primeiraData(series.values(), hoje), hoje), hoje);
        var valorDoMesAnterior = historico.get(historico.size() - 2).valor();

        return new CarteiraDTO(
                aportado,
                valorAtual,
                rendimento,
                ValorUtil.fracao(rendimento, aportado),
                VariacaoDTO.entre(valorAtual, valorDoMesAnterior),
                reserva(investimentos),
                alocacao(investimentos, valorAtual),
                historico,
                posicoes(investimentos, valorAtual));
    }

    @Transactional(readOnly = true)
    public List<PontoEvolucaoDTO> evolucaoNosMeses(List<YearMonth> meses) {
        var fim = meses.stream().map(YearMonth::atEndOfMonth).max(Comparator.naturalOrder()).orElseGet(LocalDate::now);
        return pontosDaCarteira(seriesPorInvestimento(fim).values(), meses, LocalDate.now());
    }

    @Cacheable("investimentos")
    @Transactional(readOnly = true)
    public ExtratoInvestimentoDTO buscarExtrato(UUID id) {
        log.info("Buscando o extrato do investimento... - ID: [{}]", id);
        var hoje = LocalDate.now();
        var investimento = buscar(id);
        var serie = serie(movimentacaoInvestimentoRepository.findByInvestimentoId(id));
        var valorDaCarteira = ValorUtil.dinheiro(investimentoRepository.resumirCarteira().valorAtual());
        var aportes = aportes(serie);

        return new ExtratoInvestimentoDTO(
                posicao(investimento, valorDaCarteira),
                aportes.size(),
                aportes.isEmpty() ? null : aportes.getLast().data(),
                serie.reversed(),
                evolucao(serie, hoje));
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoDTO salvar(SalvarInvestimentoDTO salvarInvestimentoDTO) {
        log.info("Salvando o investimento... - Nome: {}", salvarInvestimentoDTO.nome());
        contaRepository.travarSaldos();

        recusarAcaoPorValor(salvarInvestimentoDTO);

        var investimento = investimentoRepository.save(investimentoMapper.toEntity(salvarInvestimentoDTO));
        var conta = buscarConta(salvarInvestimentoDTO.idConta());

        return atualizarPosicao(investimento, movimentacoesDoCadastro(investimento, salvarInvestimentoDTO, conta));
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoDTO salvarAcao(SalvarAcaoDTO salvarAcaoDTO) {
        log.info("Salvando a ação... - Código: {}", salvarAcaoDTO.codigo());
        contaRepository.travarSaldos();

        var investimento = investimentoRepository.save(investimentoMapper.toEntity(salvarAcaoDTO, codigoDaAcao(salvarAcaoDTO.codigo())));
        var conta = buscarConta(salvarAcaoDTO.idConta());

        return atualizarPosicao(investimento, movimentacoesDaAcao(investimento, salvarAcaoDTO, conta));
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoDTO atualizar(UUID id, AtualizarInvestimentoDTO atualizarInvestimentoDTO) {
        log.info("Atualizando o investimento... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarClasse(investimento, atualizarInvestimentoDTO.classeAtivo());

        investimentoMapper.updateEntity(atualizarInvestimentoDTO, investimento);

        if (investimento.getClasseAtivo() != ClasseAtivo.ACOES) return paraDTO(investimento);

        return atualizarAcao(investimento, atualizarInvestimentoDTO);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoDTO salvarAporte(UUID id, SalvarAporteInvestimentoDTO salvarAporteInvestimentoDTO) {
        log.info("Salvando o aporte do investimento... - ID: [{}] - Data: {}", id, salvarAporteInvestimentoDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorValor(investimento);
        validarData(investimento, salvarAporteInvestimentoDTO.data(), "do aporte");
        var conta = buscarConta(salvarAporteInvestimentoDTO.idConta());

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(salvarAporteInvestimentoDTO), conta);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoDTO salvarResgate(UUID id, SalvarResgateInvestimentoDTO salvarResgateInvestimentoDTO) {
        log.info("Salvando o resgate do investimento... - ID: [{}] - Data: {}", id, salvarResgateInvestimentoDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorValor(investimento);
        validarData(investimento, salvarResgateInvestimentoDTO.data(), "do resgate");
        validarResgate(investimento, salvarResgateInvestimentoDTO.valor());
        var conta = buscarConta(salvarResgateInvestimentoDTO.idConta());

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(salvarResgateInvestimentoDTO), conta);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoDTO salvarSaldo(UUID id, SalvarSaldoInvestimentoDTO salvarSaldoInvestimentoDTO) {
        log.info("Salvando o saldo do investimento... - ID: [{}] - Data: {}", id, salvarSaldoInvestimentoDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorValor(investimento);
        validarData(investimento, salvarSaldoInvestimentoDTO.data(), "do saldo");

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(salvarSaldoInvestimentoDTO), null);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoDTO salvarCompra(UUID id, SalvarCompraAcaoDTO salvarCompraAcaoDTO) {
        log.info("Salvando a compra de ações... - ID: [{}] - Data: {}", id, salvarCompraAcaoDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorQuantidade(investimento);
        validarData(investimento, salvarCompraAcaoDTO.data(), "da compra");
        var conta = buscarConta(salvarCompraAcaoDTO.idConta());
        var custo = custoDaCompra(salvarCompraAcaoDTO.quantidade(), salvarCompraAcaoDTO.precoUnitario(), salvarCompraAcaoDTO.taxas());

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(salvarCompraAcaoDTO, custo), conta);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoDTO salvarVenda(UUID id, SalvarVendaAcaoDTO salvarVendaAcaoDTO) {
        log.info("Salvando a venda de ações... - ID: [{}] - Data: {}", id, salvarVendaAcaoDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorQuantidade(investimento);
        validarData(investimento, salvarVendaAcaoDTO.data(), "da venda");
        validarVenda(investimento, salvarVendaAcaoDTO.quantidade());
        var conta = buscarConta(salvarVendaAcaoDTO.idConta());
        var valor = valorDaVenda(salvarVendaAcaoDTO.quantidade(), salvarVendaAcaoDTO.precoUnitario(), salvarVendaAcaoDTO.taxas());

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(salvarVendaAcaoDTO, valor), conta);

        return atualizarPosicao(investimento);
    }

    @Transactional
    @LimparCachesDeInvestimento
    public InvestimentoDTO salvarCotacao(UUID id, SalvarCotacaoAcaoDTO salvarCotacaoAcaoDTO) {
        log.info("Salvando a cotação da ação... - ID: [{}] - Data: {}", id, salvarCotacaoAcaoDTO.data());
        contaRepository.travarSaldos();

        var investimento = buscar(id);
        validarPorQuantidade(investimento);
        validarData(investimento, salvarCotacaoAcaoDTO.data(), "da cotação");
        var saldo = ValorUtil.dinheiro(investimento.getQuantidade().multiply(salvarCotacaoAcaoDTO.cotacao()));

        movimentar(investimento, movimentacaoInvestimentoMapper.toEntity(salvarCotacaoAcaoDTO, saldo), null);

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

    private List<MovimentacaoInvestimento> movimentacoesDoCadastro(Investimento investimento, SalvarInvestimentoDTO salvarInvestimentoDTO, Conta conta) {
        var movimentacoes = new ArrayList<MovimentacaoInvestimento>();
        movimentacoes.add(movimentar(investimento, movimentacaoInvestimentoMapper.toAplicacaoInicial(salvarInvestimentoDTO), conta));

        if (salvarInvestimentoDTO.valorAtual().compareTo(salvarInvestimentoDTO.aportado()) != 0) {
            movimentacoes.add(movimentar(investimento, movimentacaoInvestimentoMapper.toSaldoDoCadastro(salvarInvestimentoDTO, LocalDate.now()), null));
        }

        return movimentacoes;
    }

    private List<MovimentacaoInvestimento> movimentacoesDaAcao(Investimento investimento, SalvarAcaoDTO salvarAcaoDTO, Conta conta) {
        var custo = custoDaCompra(salvarAcaoDTO.quantidade(), salvarAcaoDTO.precoUnitario(), salvarAcaoDTO.taxas());
        var movimentacoes = new ArrayList<MovimentacaoInvestimento>();
        movimentacoes.add(movimentar(investimento, movimentacaoInvestimentoMapper.toPrimeiraCompra(salvarAcaoDTO, custo), conta));

        if (salvarAcaoDTO.cotacao() != null && salvarAcaoDTO.cotacao().compareTo(salvarAcaoDTO.precoUnitario()) != 0) {
            var saldo = ValorUtil.dinheiro(salvarAcaoDTO.quantidade().multiply(salvarAcaoDTO.cotacao()));
            movimentacoes.add(movimentar(investimento, movimentacaoInvestimentoMapper.toCotacaoDoCadastro(salvarAcaoDTO, saldo, LocalDate.now()), null));
        }

        return movimentacoes;
    }

    private InvestimentoDTO atualizarAcao(Investimento investimento, AtualizarInvestimentoDTO atualizarInvestimentoDTO) {
        investimento.setCodigo(codigoDaAcao(atualizarInvestimentoDTO.codigo()));

        if (investimento.getQuantidade() != null) return paraDTO(investimento);

        return converterParaQuantidade(investimento, quantidadeDaAcao(atualizarInvestimentoDTO.quantidade()));
    }

    private InvestimentoDTO converterParaQuantidade(Investimento investimento, BigDecimal quantidade) {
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

    private InvestimentoDTO atualizarPosicao(Investimento investimento) {
        return atualizarPosicao(investimento, movimentacaoInvestimentoRepository.findByInvestimentoId(investimento.getId()));
    }

    private InvestimentoDTO atualizarPosicao(Investimento investimento, List<MovimentacaoInvestimento> movimentacoes) {
        var serie = serie(movimentacoes);

        investimentoMapper.atualizarPosicao(serie.getFirst(), serie.getLast(), cotacaoAtual(serie), investimento);

        return paraDTO(investimento);
    }

    private InvestimentoDTO paraDTO(Investimento investimento) {
        return investimentoMapper.toDTO(investimento, precoMedio(investimento));
    }

    private Map<UUID, List<MovimentacaoInvestimentoDTO>> seriesPorInvestimento(LocalDate fim) {
        return movimentacaoInvestimentoRepository.buscarComContaAte(fim)
                .stream()
                .collect(Collectors.groupingBy(
                        movimentacao -> movimentacao.getInvestimento().getId(),
                        Collectors.collectingAndThen(Collectors.toList(), this::serie)));
    }

    private List<MovimentacaoInvestimentoDTO> serie(List<MovimentacaoInvestimento> movimentacoes) {
        var posicao = PosicaoNaSerie.inicial();
        var serie = new ArrayList<MovimentacaoInvestimentoDTO>();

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

    private List<MovimentacaoInvestimentoDTO> aportes(List<MovimentacaoInvestimentoDTO> serie) {
        return serie.stream()
                .filter(movimentacao -> movimentacao.tipo() == TipoMovimentacaoInvestimento.APORTE)
                .toList();
    }

    private List<PontoEvolucaoDTO> evolucao(List<MovimentacaoInvestimentoDTO> serie, LocalDate hoje) {
        return janela(serie.getFirst().data(), hoje)
                .stream()
                .map(mes -> ponto(List.of(serie), mes, hoje))
                .toList();
    }

    private LocalDate primeiraData(Collection<List<MovimentacaoInvestimentoDTO>> series, LocalDate hoje) {
        return series.stream()
                .map(serie -> serie.getFirst().data())
                .min(Comparator.naturalOrder())
                .orElse(hoje);
    }

    private BigDecimal cotacaoAtual(List<MovimentacaoInvestimentoDTO> serie) {
        return serie.reversed()
                .stream()
                .map(MovimentacaoInvestimentoDTO::precoUnitario)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private BigDecimal precoMedio(Investimento investimento) {
        if (investimento.getQuantidade() == null || investimento.getQuantidade().signum() <= 0) return null;

        return investimento.getAportado().divide(investimento.getQuantidade(), 2, RoundingMode.HALF_UP);
    }

    private List<PontoEvolucaoDTO> pontosDaCarteira(Collection<List<MovimentacaoInvestimentoDTO>> series, List<YearMonth> meses, LocalDate hoje) {
        return meses.stream()
                .map(mes -> ponto(series, mes, hoje))
                .toList();
    }

    private PontoEvolucaoDTO ponto(Collection<List<MovimentacaoInvestimentoDTO>> series, YearMonth mes, LocalDate hoje) {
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

        return new PontoEvolucaoDTO(MesDoAno.rotulo(mes), mes, ValorUtil.dinheiro(aportado), ValorUtil.dinheiro(valor));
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

    private void recusarAcaoPorValor(SalvarInvestimentoDTO salvarInvestimentoDTO) {
        if (salvarInvestimentoDTO.classeAtivo() == ClasseAtivo.ACOES) {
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

    private String codigoDaAcao(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            log.error("Informe o código da ação, como PETR4!");
            throw new CodigoDaAcaoObrigatorioException("Informe o código da ação, como PETR4!");
        }

        return codigo.toUpperCase(Locale.ROOT);
    }

    private BigDecimal quantidadeDaAcao(BigDecimal quantidade) {
        if (quantidade == null) {
            log.error("Informe quantas ações você tem para acompanhar a cotação!");
            throw new QuantidadeDeAcoesObrigatoriaException("Informe quantas ações você tem para acompanhar a cotação!");
        }

        return quantidade;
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

    private ReservaEmergenciaDTO reserva(List<Investimento> investimentos) {
        var reservas = investimentos.stream()
                .filter(investimento -> Boolean.TRUE.equals(investimento.getReservaEmergencia()))
                .toList();

        var aportado = somar(reservas, Investimento::getAportado);
        var valorAtual = somar(reservas, Investimento::getValorAtual);

        return new ReservaEmergenciaDTO(aportado, valorAtual, valorAtual.subtract(aportado), reservas.size());
    }

    private List<AlocacaoDTO> alocacao(List<Investimento> investimentos, BigDecimal valorDaCarteira) {
        return investimentos.stream()
                .collect(Collectors.groupingBy(Investimento::getClasseAtivo, () -> new EnumMap<>(ClasseAtivo.class), Collectors.toList()))
                .entrySet()
                .stream()
                .map(classe -> alocacaoDaClasse(classe.getKey(), classe.getValue(), valorDaCarteira))
                .sorted(Comparator.comparing(AlocacaoDTO::valorAtual, Comparator.reverseOrder()))
                .toList();
    }

    private AlocacaoDTO alocacaoDaClasse(ClasseAtivo classe, List<Investimento> investimentos, BigDecimal valorDaCarteira) {
        var aportado = somar(investimentos, Investimento::getAportado);
        var valorAtual = somar(investimentos, Investimento::getValorAtual);

        return new AlocacaoDTO(
                classe,
                aportado,
                valorAtual,
                valorAtual.subtract(aportado),
                ValorUtil.fracao(valorAtual, valorDaCarteira),
                investimentos.size());
    }

    private List<PosicaoDTO> posicoes(List<Investimento> investimentos, BigDecimal valorDaCarteira) {
        return investimentos.stream()
                .sorted(MAIOR_VALOR_PRIMEIRO)
                .map(investimento -> posicao(investimento, valorDaCarteira))
                .toList();
    }

    private PosicaoDTO posicao(Investimento investimento, BigDecimal valorDaCarteira) {
        var rendimento = investimento.getValorAtual().subtract(investimento.getAportado());

        return new PosicaoDTO(
                paraDTO(investimento),
                rendimento,
                ValorUtil.fracao(rendimento, investimento.getAportado()),
                ValorUtil.fracao(investimento.getValorAtual(), valorDaCarteira));
    }

    private BigDecimal somar(List<Investimento> investimentos, Function<Investimento, BigDecimal> valor) {
        return ValorUtil.somarEmReais(investimentos.stream().map(valor));
    }
}