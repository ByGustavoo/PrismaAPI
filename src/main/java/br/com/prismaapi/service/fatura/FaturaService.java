package br.com.prismaapi.service.fatura;

import br.com.prismaapi.config.cache.LimparCachesDeFatura;
import br.com.prismaapi.enums.SituacaoFatura;
import br.com.prismaapi.enums.SituacaoParcela;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.enums.TipoCategoria;
import br.com.prismaapi.exceptions.CartaoSemContaDePagamentoException;
import br.com.prismaapi.exceptions.CategoriaInexistenteException;
import br.com.prismaapi.exceptions.FaturaJaPagaException;
import br.com.prismaapi.exceptions.FaturaNaoEncontradaException;
import br.com.prismaapi.exceptions.PagamentoDeFaturaNaoEncontradoException;
import br.com.prismaapi.model.dto.cartao.projection.DespesaCartaoProjecao;
import br.com.prismaapi.model.dto.compraparcelada.ParcelaResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.projection.ParcelaPagaProjecao;
import br.com.prismaapi.model.dto.dashboard.fatura.FaturaResponseDTO;
import br.com.prismaapi.model.dto.dashboard.projection.ParcelaProjecao;
import br.com.prismaapi.model.dto.fatura.DetalheFaturaResponseDTO;
import br.com.prismaapi.model.dto.fatura.FaturaCartaoResponseDTO;
import br.com.prismaapi.model.dto.fatura.FaturaIdentificada;
import br.com.prismaapi.model.dto.fatura.FiltroFaturaRequestDTO;
import br.com.prismaapi.model.dto.fatura.ItemFaturaResponseDTO;
import br.com.prismaapi.model.dto.fatura.ParcelaItemFaturaResponseDTO;
import br.com.prismaapi.model.dto.fatura.ValoresPorMesDaFatura;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.categoria.Categoria;
import br.com.prismaapi.model.entity.compraparcelada.CompraParcelada;
import br.com.prismaapi.model.entity.conta.Conta;
import br.com.prismaapi.model.entity.parcelapaga.ParcelaPaga;
import br.com.prismaapi.model.mapper.compraparcelada.CompraParceladaMapper;
import br.com.prismaapi.model.mapper.fatura.FaturaMapper;
import br.com.prismaapi.model.mapper.lancamento.LancamentoMapper;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.categoria.CategoriaRepository;
import br.com.prismaapi.repository.compraparcelada.CompraParceladaRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.parcelapaga.ParcelaPagaRepository;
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
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class FaturaService {

    private final FaturaMapper faturaMapper;
    private final ContaRepository contaRepository;
    private final CartaoRepository cartaoRepository;
    private final LancamentoMapper lancamentoMapper;
    private final CategoriaRepository categoriaRepository;
    private final LancamentoRepository lancamentoRepository;
    private final CompraParceladaMapper compraParceladaMapper;
    private final ParcelaPagaRepository parcelaPagaRepository;
    private final CompraParceladaRepository compraParceladaRepository;
    private static final Pattern FORMATO_DO_ID = Pattern.compile("^([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})-(\\d{4}-(?:0[1-9]|1[0-2]))$");

    @Cacheable("faturas")
    @Transactional(readOnly = true)
    public List<FaturaCartaoResponseDTO> listar(FiltroFaturaRequestDTO filtro) {
        log.info("Listando as faturas... - ID do Cartão: [{}] - Data Inicial: {} - Data Final: {}", filtro.idCartao(), filtro.dataInicial(), filtro.dataFinal());

        var cartoes = cartaoRepository.findByTipo(TipoCartao.CREDITO)
                .stream()
                .filter(cartao -> filtro.idCartao() == null || cartao.getId().equals(filtro.idCartao()))
                .toList();

        return montarFaturas(cartoes, LocalDate.now(), null, pagamentosPorCompra())
                .stream()
                .filter(fatura -> dentroDoRecorte(YearMonth.parse(fatura.mes()), filtro.dataInicial(), filtro.dataFinal()))
                .sorted(Comparator.comparing(FaturaCartaoResponseDTO::dataVencimento)
                        .thenComparing(FaturaCartaoResponseDTO::nomeCartao, TextoUtil.ORDEM_ALFABETICA))
                .toList();
    }

    @Cacheable("faturas")
    @Transactional(readOnly = true)
    public DetalheFaturaResponseDTO detalhar(String id) {
        log.info("Detalhando a fatura... - ID: [{}]", id);
        var hoje = LocalDate.now();
        var fatura = identificar(id);
        var pagamentos = pagamentosPorCompra();

        return faturaMapper.toDetalheDTO(buscarFatura(fatura, hoje, pagamentos), itens(fatura.cartao(), fatura.mes(), hoje, pagamentos));
    }

    @Transactional
    @LimparCachesDeFatura
    public FaturaCartaoResponseDTO salvarPagamento(String id) {
        log.info("Salvando o pagamento da fatura... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var hoje = LocalDate.now();
        var fatura = identificar(id);
        var pagamentos = pagamentosPorCompra();

        validarEmAberto(buscarFatura(fatura, hoje, pagamentos));

        var conta = contaDePagamento(fatura.cartao());

        pagarParcelasEmAberto(fatura.cartao(), fatura.mes(), hoje, pagamentos);
        pagarDespesasDoCartao(fatura.cartao(), fatura.mes(), hoje, conta);

        return buscarFatura(fatura, hoje, pagamentosPorCompra());
    }

    @Transactional
    @LimparCachesDeFatura
    public void deletarPagamento(String id) {
        log.info("Deletando o pagamento da fatura... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var fatura = identificar(id);

        validarComPagamento(buscarFatura(fatura, LocalDate.now(), pagamentosPorCompra()), id);

        desfazerPagamentos(pagamentosDeParcelaDaFatura(fatura.cartao(), fatura.mes()));
        estornarDespesasDoCartao(fatura.cartao(), fatura.mes());
    }

    @Transactional
    public ParcelaPaga pagarParcela(CompraParcelada compra, int numero, LocalDate hoje) {
        return pagarParcela(compra, numero, hoje, compra.getCategoria() != null ? compra.getCategoria() : outrasDespesas());
    }

    @Transactional
    public void desfazerPagamentoDeParcela(ParcelaPaga pagamento) {
        desfazerPagamentos(List.of(pagamento));
    }

    @Transactional(readOnly = true)
    public FaturaResponseDTO faturaEmDestaque(YearMonth mes, LocalDate hoje) {
        var faturas = montarFaturas(cartaoRepository.findByTipo(TipoCartao.CREDITO), hoje, mes, pagamentosPorCompra());
        var faturasDoMes = faturasDoMes(faturas, mes);

        if (!mes.equals(YearMonth.from(hoje)) || faturasDoMes.stream().anyMatch(fatura -> fatura.situacao() != SituacaoFatura.PAGA)) {
            return destaque(faturasDoMes);
        }

        var faturasDoProximoMes = faturasDoMes(faturas, mes.plusMonths(1));
        return faturasDoProximoMes.isEmpty() ? destaque(faturasDoMes) : destaque(faturasDoProximoMes);
    }

    @Transactional(readOnly = true)
    public List<FaturaCartaoResponseDTO> faturasRecentes(List<Cartao> cartoes, LocalDate hoje) {
        return montarFaturas(cartoes, hoje, YearMonth.from(hoje).minusMonths(2), pagamentosPorCompra());
    }

    @Transactional(readOnly = true)
    public Map<UUID, BigDecimal> limitesComprometidos(List<Cartao> cartoes, LocalDate hoje) {
        return somarLimitesComprometidos(cartoes, faturasRecentes(cartoes, hoje));
    }

    public Map<UUID, BigDecimal> somarLimitesComprometidos(List<Cartao> cartoes, List<FaturaCartaoResponseDTO> faturas) {
        var limites = cartoes.stream()
                .filter(this::deCreditoComCiclo)
                .collect(Collectors.toMap(Cartao::getId, cartao -> BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), (primeiro, segundo) -> primeiro, HashMap::new));

        faturas.stream()
                .filter(fatura -> limites.containsKey(fatura.idCartao()))
                .filter(fatura -> fatura.situacao() != SituacaoFatura.VENCIDA)
                .forEach(fatura -> limites.merge(fatura.idCartao(), fatura.valorRestante(), BigDecimal::add));

        return limites;
    }

    public List<ParcelaResponseDTO> cronograma(CompraParcelada compra, LocalDate hoje, Map<Integer, LocalDate> pagamentos) {
        var cronograma = new ArrayList<ParcelaResponseDTO>();

        for (var indice = 0; indice < compra.getParcelas(); indice++) {
            cronograma.add(parcelaDoCronograma(compra, indice, hoje, pagamentos, cronograma));
        }

        return cronograma;
    }

    @Transactional(readOnly = true)
    public Map<UUID, Map<Integer, LocalDate>> pagamentosPorCompra() {
        return parcelaPagaRepository.buscarPagamentos()
                .stream()
                .collect(Collectors.groupingBy(
                        ParcelaPagaProjecao::compraParceladaId,
                        Collectors.toMap(pagamento -> pagamento.numero().intValue(), ParcelaPagaProjecao::dataPagamento)));
    }

    @Transactional(readOnly = true)
    public NavigableMap<LocalDate, BigDecimal> parcelasPorDataDePagamento(LocalDate hoje) {
        var parcelas = new TreeMap<LocalDate, BigDecimal>();
        var pagamentos = pagamentosPorCompra();

        compraParceladaRepository.buscarComCartao().forEach(compra -> {
            var pagamentosDaCompra = pagamentos.getOrDefault(compra.getId(), Map.of());

            cronograma(compra, hoje, pagamentosDaCompra)
                    .forEach(parcela -> parcelas.merge(dataDePagamento(parcela, pagamentosDaCompra), parcela.valor(), BigDecimal::add));
        });

        return parcelas;
    }

    public LocalDate vencimentoDaCompra(Cartao cartao, LocalDate data) {
        return temCicloDefinido(cartao) ? vencimento(cartao, mesDaFatura(cartao, data)) : data;
    }

    public NavigableMap<LocalDate, BigDecimal> parcelasDaCompra(Cartao cartao, BigDecimal valorTotal, Short quantidade, LocalDate dataCompra) {
        var parcelas = new TreeMap<LocalDate, BigDecimal>();
        var primeiroMes = mesDaFatura(cartao, dataCompra);

        for (var indice = 0; indice < quantidade; indice++) {
            parcelas.put(vencimento(cartao, primeiroMes.plusMonths(indice)), valorDaParcela(valorTotal, quantidade, indice));
        }

        return parcelas;
    }

    public String idDaFatura(Cartao cartao, YearMonth mes) {
        return "%s-%s".formatted(cartao.getId(), mes);
    }

    public YearMonth mesDaFatura(Cartao cartao, LocalDate data) {
        var mes = YearMonth.from(data);
        return data.isAfter(diaDoMes(mes, cartao.getDiaFechamento())) ? mes.plusMonths(1) : mes;
    }

    public LocalDate vencimento(Cartao cartao, YearMonth mes) {
        var mesDoVencimento = cartao.getDiaVencimento() > cartao.getDiaFechamento() ? mes : mes.plusMonths(1);
        return diaDoMes(mesDoVencimento, cartao.getDiaVencimento());
    }

    public boolean deCreditoComCiclo(Cartao cartao) {
        return cartao.getTipo() == TipoCartao.CREDITO && temCicloDefinido(cartao);
    }

    private FaturaIdentificada identificar(String id) {
        var partes = FORMATO_DO_ID.matcher(id);

        if (!partes.matches()) {
            throw faturaNaoEncontrada(id);
        }

        var cartao = cartaoRepository.findById(UUID.fromString(partes.group(1)))
                .filter(this::deCreditoComCiclo)
                .orElseThrow(() -> faturaNaoEncontrada(id));

        return new FaturaIdentificada(id, cartao, YearMonth.parse(partes.group(2)));
    }

    private void pagarParcelasEmAberto(Cartao cartao, YearMonth mes, LocalDate hoje, Map<UUID, Map<Integer, LocalDate>> pagamentos) {
        var emAberto = comprasDaFatura(cartao, mes)
                .stream()
                .filter(compra -> !pagamentos.getOrDefault(compra.getId(), Map.of()).containsKey(numeroNoMes(compra.getPrimeiroMes(), mes)))
                .toList();

        var semCategoria = emAberto.stream().anyMatch(compra -> compra.getCategoria() == null) ? outrasDespesas() : null;

        emAberto.forEach(compra -> pagarParcela(compra, numeroNoMes(compra.getPrimeiroMes(), mes), hoje, compra.getCategoria() != null ? compra.getCategoria() : semCategoria));
    }

    private ParcelaPaga pagarParcela(CompraParcelada compra, int numero, LocalDate hoje, Categoria categoria) {
        var conta = contaDePagamento(compra.getCartao());
        var valor = valorDaParcela(compra.getValorTotal(), compra.getParcelas(), numero - 1L);
        var pagamento = parcelaPagaRepository.save(compraParceladaMapper.toParcelaPaga(compra, (short) numero, hoje));

        lancamentoRepository.save(lancamentoMapper.toPagamentoDeParcela(pagamento, conta, categoria, valor, descricaoDaParcela(compra, numero)));
        SaldoUtil.movimentar(conta, valor.negate());

        return pagamento;
    }

    private void pagarDespesasDoCartao(Cartao cartao, YearMonth mes, LocalDate hoje, Conta conta) {
        var abertura = aberturaDoCiclo(cartao, mes);
        var fechamento = diaDoMes(mes, cartao.getDiaFechamento());
        var despesasEmAberto = ValorUtil.zeroSeNulo(lancamentoRepository.somarDespesasEmAbertoDoCartao(cartao.getId(), abertura, fechamento));

        lancamentoRepository.marcarDespesasDoCartaoComoPagas(cartao.getId(), abertura, fechamento, hoje, conta);
        SaldoUtil.movimentar(conta, despesasEmAberto.negate());
    }

    private List<ParcelaPaga> pagamentosDeParcelaDaFatura(Cartao cartao, YearMonth mes) {
        var numeros = comprasDaFatura(cartao, mes)
                .stream()
                .collect(Collectors.toMap(CompraParcelada::getId, compra -> (short) numeroNoMes(compra.getPrimeiroMes(), mes)));

        if (numeros.isEmpty()) return List.of();

        return parcelaPagaRepository.findByCompraParceladaIdIn(numeros.keySet())
                .stream()
                .filter(pagamento -> pagamento.getNumero().equals(numeros.get(pagamento.getCompraParcelada().getId())))
                .toList();
    }

    private void estornarDespesasDoCartao(Cartao cartao, YearMonth mes) {
        var abertura = aberturaDoCiclo(cartao, mes);
        var fechamento = diaDoMes(mes, cartao.getDiaFechamento());

        lancamentoRepository.buscarDespesasDoCartao(cartao.getId(), abertura, fechamento)
                .stream()
                .filter(despesa -> despesa.getContaPagamentoFatura() != null)
                .forEach(despesa -> SaldoUtil.movimentar(despesa.getContaPagamentoFatura(), despesa.getValor()));

        lancamentoRepository.desmarcarDespesasDoCartao(cartao.getId(), abertura, fechamento);
    }

    private void desfazerPagamentos(List<ParcelaPaga> pagamentos) {
        if (pagamentos.isEmpty()) return;

        var lancamentos = lancamentoRepository.findByParcelaPagaIdIn(pagamentos.stream().map(ParcelaPaga::getId).toList());

        lancamentos.forEach(lancamento -> SaldoUtil.movimentar(lancamento.getConta(), lancamento.getValor()));

        lancamentoRepository.deleteAllInBatch(lancamentos);
        parcelaPagaRepository.deleteAllInBatch(pagamentos);
    }

    private List<FaturaCartaoResponseDTO> montarFaturas(List<Cartao> cartoes, LocalDate hoje, YearMonth desde, Map<UUID, Map<Integer, LocalDate>> pagamentos) {
        var cartoesDeCredito = cartoes.stream()
                .filter(this::deCreditoComCiclo)
                .toList();

        if (cartoesDeCredito.isEmpty()) {
            return List.of();
        }

        var idsCartoes = cartoesDeCredito.stream().map(Cartao::getId).toList();
        var despesas = despesasPorCartao(idsCartoes, desde);
        var parcelas = parcelasPorCartao(idsCartoes);

        return cartoesDeCredito.stream()
                .flatMap(cartao -> montarFaturasDoCartao(cartao, hoje, desde, despesas.getOrDefault(cartao.getId(), List.of()), parcelas.getOrDefault(cartao.getId(), List.of()), pagamentos).stream())
                .toList();
    }

    private Map<UUID, List<DespesaCartaoProjecao>> despesasPorCartao(List<UUID> idsCartoes, YearMonth desde) {
        var inicio = desde != null ? desde.minusMonths(1).atDay(1) : null;

        return lancamentoRepository.agruparDespesasDosCartoes(idsCartoes, inicio)
                .stream()
                .collect(Collectors.groupingBy(DespesaCartaoProjecao::cartaoId));
    }

    private Map<UUID, List<ParcelaProjecao>> parcelasPorCartao(List<UUID> idsCartoes) {
        return compraParceladaRepository.buscarParcelasDosCartoes(idsCartoes)
                .stream()
                .collect(Collectors.groupingBy(ParcelaProjecao::cartaoId));
    }

    private List<FaturaCartaoResponseDTO> montarFaturasDoCartao(Cartao cartao, LocalDate hoje, YearMonth desde, List<DespesaCartaoProjecao> despesas, List<ParcelaProjecao> parcelas, Map<UUID, Map<Integer, LocalDate>> pagamentos) {
        var valores = new ValoresPorMesDaFatura();

        despesas.forEach(despesa -> valores.somarDespesas(mesDaFatura(cartao, despesa.data()), despesa.valor(), ValorUtil.zeroSeNulo(despesa.valorPago()), despesa.quantidade()));
        parcelas.forEach(parcela -> somarParcelas(parcela, desde, pagamentos.getOrDefault(parcela.id(), Map.of()), valores));

        return encadearFaturas(cartao, valores, desde, hoje);
    }

    private void somarParcelas(ParcelaProjecao parcela, YearMonth desde, Map<Integer, LocalDate> pagamentosDaCompra, ValoresPorMesDaFatura valores) {
        for (var indice = 0; indice < parcela.parcelas(); indice++) {
            var mes = YearMonth.from(parcela.primeiroMes()).plusMonths(indice);

            if (desde != null && mes.isBefore(desde)) continue;

            valores.somarParcela(mes, valorDaParcela(parcela.valorTotal(), parcela.parcelas(), indice), pagamentosDaCompra.containsKey(indice + 1));
        }
    }

    private List<FaturaCartaoResponseDTO> encadearFaturas(Cartao cartao, ValoresPorMesDaFatura valores, YearMonth desde, LocalDate hoje) {
        var faturas = new ArrayList<FaturaCartaoResponseDTO>();
        BigDecimal totalAnterior = null;

        for (var fatura : valores.totaisDesde(desde).entrySet()) {
            var mes = fatura.getKey();
            var montada = montarFatura(cartao, mes, fatura.getValue(), valores.pago(mes), valores.quantidade(mes), totalAnterior, hoje);

            faturas.add(montada);
            totalAnterior = montada.total();
        }

        return faturas;
    }

    private FaturaCartaoResponseDTO montarFatura(Cartao cartao, YearMonth mes, BigDecimal total, BigDecimal pago, Long quantidadeItens, BigDecimal totalAnterior, LocalDate hoje) {
        var fechamento = diaDoMes(mes, cartao.getDiaFechamento());
        var vencimento = vencimento(cartao, mes);
        var valorTotal = ValorUtil.dinheiro(total);
        var valorPago = ValorUtil.dinheiro(pago);

        return new FaturaCartaoResponseDTO(
                idDaFatura(cartao, mes),
                cartao.getId(),
                cartao.getNome(),
                mes.toString(),
                valorTotal,
                valorPago,
                valorTotal.subtract(valorPago),
                situacao(aberturaDoCiclo(cartao, mes), fechamento, vencimento, hoje, quitada(valorTotal, valorPago)),
                fechamento,
                vencimento,
                quantidadeItens.intValue(),
                totalAnterior);
    }

    private FaturaCartaoResponseDTO buscarFatura(FaturaIdentificada fatura, LocalDate hoje, Map<UUID, Map<Integer, LocalDate>> pagamentos) {
        var mes = fatura.mes();
        var cartoes = List.of(fatura.cartao());
        var recentes = montarFaturas(cartoes, hoje, mes.minusMonths(1), pagamentos);
        var temAnterior = recentes.stream().anyMatch(montada -> montada.mes().equals(mes.minusMonths(1).toString()));

        return (temAnterior ? recentes : montarFaturas(cartoes, hoje, null, pagamentos))
                .stream()
                .filter(montada -> montada.mes().equals(mes.toString()))
                .findFirst()
                .orElseThrow(() -> faturaNaoEncontrada(fatura.id()));
    }

    private List<FaturaResponseDTO> faturasDoMes(List<FaturaCartaoResponseDTO> faturas, YearMonth mes) {
        return faturas.stream()
                .filter(fatura -> fatura.mes().equals(mes.toString()))
                .filter(fatura -> fatura.total().signum() > 0)
                .map(faturaMapper::toResumoDTO)
                .toList();
    }

    private FaturaResponseDTO destaque(List<FaturaResponseDTO> faturas) {
        return faturas.stream()
                .max(Comparator.comparing((FaturaResponseDTO fatura) -> fatura.situacao() == SituacaoFatura.ABERTA)
                        .thenComparing(FaturaResponseDTO::total))
                .orElse(null);
    }

    private List<CompraParcelada> comprasDaFatura(Cartao cartao, YearMonth mes) {
        return compraParceladaRepository.buscarDoCartaoAte(cartao.getId(), mes.atDay(1))
                .stream()
                .filter(compra -> alcancaOMes(compra.getPrimeiroMes(), compra.getParcelas(), mes))
                .toList();
    }

    private List<ItemFaturaResponseDTO> itens(Cartao cartao, YearMonth mes, LocalDate hoje, Map<UUID, Map<Integer, LocalDate>> pagamentos) {
        var despesas = lancamentoRepository.buscarDespesasDoCartao(cartao.getId(), aberturaDoCiclo(cartao, mes), diaDoMes(mes, cartao.getDiaFechamento()))
                .stream()
                .map(faturaMapper::toItemDTO);

        var parcelas = comprasDaFatura(cartao, mes)
                .stream()
                .map(compra -> itemDaParcela(compra, mes, hoje, pagamentos.getOrDefault(compra.getId(), Map.of())));

        return Stream.concat(despesas, parcelas)
                .sorted(Comparator.comparing(ItemFaturaResponseDTO::data).reversed()
                        .thenComparing(ItemFaturaResponseDTO::descricao, TextoUtil.ORDEM_ALFABETICA))
                .toList();
    }

    private ItemFaturaResponseDTO itemDaParcela(CompraParcelada compra, YearMonth mes, LocalDate hoje, Map<Integer, LocalDate> pagamentos) {
        var numero = numeroNoMes(compra.getPrimeiroMes(), mes);
        var parcela = cronograma(compra, hoje, pagamentos).get(numero - 1);

        var parcelaDoItem = new ParcelaItemFaturaResponseDTO(
                parcela.numero(),
                compra.getParcelas().intValue(),
                compra.getId(),
                parcela.situacao(),
                parcela.pagamentoAntecipado());

        return faturaMapper.toItemParceladoDTO(compra, parcelaDoItem, parcela.valor(), pagamentos.containsKey(numero));
    }

    private Categoria outrasDespesas() {
        return categoriaRepository.findByNomeAndTipo("Outras despesas", TipoCategoria.DESPESA)
                .orElseThrow(() -> {
                    log.error("A compra parcelada não tem categoria: escolha uma antes de registrar o pagamento!");
                    return new CategoriaInexistenteException("A compra parcelada não tem categoria: escolha uma antes de registrar o pagamento!");
                });
    }

    private ParcelaResponseDTO parcelaDoCronograma(CompraParcelada compra, int indice, LocalDate hoje, Map<Integer, LocalDate> pagamentos, List<ParcelaResponseDTO> anteriores) {
        var cartao = compra.getCartao();
        var mes = YearMonth.from(compra.getPrimeiroMes()).plusMonths(indice);
        var dataVencimento = temCicloDefinido(cartao) ? vencimento(cartao, mes) : mes.atEndOfMonth();
        var vencida = dataVencimento.isBefore(hoje);
        var registrada = pagamentos.containsKey(indice + 1);

        return new ParcelaResponseDTO(
                indice + 1,
                mes.toString(),
                dataVencimento,
                valorDaParcela(compra.getValorTotal(), compra.getParcelas(), indice),
                situacaoDaParcela(vencida || registrada, anteriores),
                registrada && !vencida);
    }

    private void validarEmAberto(FaturaCartaoResponseDTO fatura) {
        if (fatura.valorRestante().signum() == 0) {
            log.error("Essa fatura já está paga!");
            throw new FaturaJaPagaException("Essa fatura já está paga!");
        }
    }

    private void validarComPagamento(FaturaCartaoResponseDTO fatura, String id) {
        if (fatura.valorPago().signum() == 0) {
            log.warn("Pagamento de fatura não encontrado! - ID: [{}]", id);
            throw new PagamentoDeFaturaNaoEncontradoException("Essa fatura não tem pagamento registrado!");
        }
    }

    private Conta contaDePagamento(Cartao cartao) {
        if (cartao.getConta() == null) {
            log.error("O cartão não tem conta de pagamento! - ID: [{}]", cartao.getId());
            throw new CartaoSemContaDePagamentoException("Escolha a conta de pagamento do cartão %s antes de registrar o pagamento!".formatted(cartao.getNome()));
        }

        return cartao.getConta();
    }

    private String descricaoDaParcela(CompraParcelada compra, int numero) {
        var sufixo = " (%d/%d)".formatted(numero, compra.getParcelas());
        var limite = 160 - sufixo.length();
        var descricao = compra.getDescricao();

        return (descricao.length() > limite ? descricao.substring(0, limite).strip() : descricao) + sufixo;
    }

    private int numeroNoMes(LocalDate primeiroMes, YearMonth mes) {
        return (int) YearMonth.from(primeiroMes).until(mes, ChronoUnit.MONTHS) + 1;
    }

    public BigDecimal valorDaParcela(BigDecimal valorTotal, Short parcelas, long indice) {
        var base = valorTotal.divide(BigDecimal.valueOf(parcelas), 2, RoundingMode.DOWN);

        if (indice < parcelas - 1L) return base;

        return valorTotal.subtract(base.multiply(BigDecimal.valueOf(parcelas - 1L)));
    }

    private boolean alcancaOMes(LocalDate primeiroMes, Short parcelas, YearMonth mes) {
        var ultimaParcela = YearMonth.from(primeiroMes).plusMonths(parcelas - 1L);
        return !ultimaParcela.isBefore(mes);
    }

    private SituacaoParcela situacaoDaParcela(boolean paga, List<ParcelaResponseDTO> anteriores) {
        if (paga) return SituacaoParcela.PAGA;

        var atualJaDefinida = anteriores.stream().anyMatch(parcela -> parcela.situacao() != SituacaoParcela.PAGA);
        return atualJaDefinida ? SituacaoParcela.FUTURA : SituacaoParcela.ATUAL;
    }

    private LocalDate dataDePagamento(ParcelaResponseDTO parcela, Map<Integer, LocalDate> pagamentos) {
        var registrada = pagamentos.get(parcela.numero());
        return registrada != null && registrada.isBefore(parcela.dataVencimento()) ? registrada : parcela.dataVencimento();
    }

    private boolean dentroDoRecorte(YearMonth mes, YearMonth dataInicial, YearMonth dataFinal) {
        return (dataInicial == null || !mes.isBefore(dataInicial)) && (dataFinal == null || !mes.isAfter(dataFinal));
    }

    private boolean quitada(BigDecimal valorTotal, BigDecimal valorPago) {
        return valorPago.signum() > 0 && valorPago.compareTo(valorTotal) >= 0;
    }

    private SituacaoFatura situacao(LocalDate abertura, LocalDate fechamento, LocalDate vencimento, LocalDate hoje, boolean quitada) {
        if (hoje.isBefore(abertura)) return SituacaoFatura.FUTURA;
        if (!hoje.isAfter(fechamento)) return SituacaoFatura.ABERTA;
        if (quitada) return SituacaoFatura.PAGA;
        if (!hoje.isAfter(vencimento)) return SituacaoFatura.FECHADA;
        return SituacaoFatura.VENCIDA;
    }

    private LocalDate aberturaDoCiclo(Cartao cartao, YearMonth mes) {
        return diaDoMes(mes.minusMonths(1), cartao.getDiaFechamento()).plusDays(1);
    }

    private LocalDate diaDoMes(YearMonth mes, Short dia) {
        return mes.atDay(Math.min(dia, mes.lengthOfMonth()));
    }

    private boolean temCicloDefinido(Cartao cartao) {
        return cartao.getDiaFechamento() != null && cartao.getDiaVencimento() != null;
    }

    private FaturaNaoEncontradaException faturaNaoEncontrada(String id) {
        log.warn("Fatura não encontrada! - ID: [{}]", id);
        return new FaturaNaoEncontradaException("Fatura não encontrada!");
    }
}