package br.com.prismaapi.service.recorrente;

import br.com.prismaapi.config.cache.LimparCachesDeLancamento;
import br.com.prismaapi.enums.Frequencia;
import br.com.prismaapi.enums.SituacaoRecorrente;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.enums.TipoCategoria;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.exceptions.CategoriaObrigatoriaException;
import br.com.prismaapi.exceptions.OrigemDeReceitaInvalidaException;
import br.com.prismaapi.exceptions.OrigemInexistenteException;
import br.com.prismaapi.exceptions.RecorrenteNaoEncontradaException;
import br.com.prismaapi.model.dto.lancamento.OrigemLancamento;
import br.com.prismaapi.model.dto.lancamento.VinculosLancamento;
import br.com.prismaapi.model.dto.recorrente.RecorrenteDTO;
import br.com.prismaapi.model.dto.recorrente.ResumoRecorrentesDTO;
import br.com.prismaapi.model.dto.recorrente.SalvarRecorrenteDTO;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.recorrente.Recorrente;
import br.com.prismaapi.model.mapper.recorrente.RecorrenteMapper;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import br.com.prismaapi.service.categoria.CategoriaService;
import br.com.prismaapi.util.TextoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecorrenteService {

    private final ContaRepository contaRepository;
    private final CartaoRepository cartaoRepository;
    private final RecorrenteMapper recorrenteMapper;
    private final CategoriaService categoriaService;
    private final RecorrenteRepository recorrenteRepository;
    private final LancamentoRecorrenteService lancamentoRecorrenteService;

    @Cacheable("recorrentes")
    @Transactional(readOnly = true)
    public ResumoRecorrentesDTO resumir() {
        log.info("Resumindo as recorrentes...");
        var hoje = LocalDate.now();
        var recorrentes = listarOrdenadas(hoje);
        var custoMensal = somarPorMes(recorrentes, TipoRecorrente.DESPESA);

        return new ResumoRecorrentesDTO(
                recorrentes,
                custoMensal,
                custoMensal.multiply(BigDecimal.valueOf(12)),
                somarPorMes(recorrentes, TipoRecorrente.RECEITA),
                vencendoEmBreve(recorrentes, hoje));
    }

    @Transactional
    @LimparCachesDeLancamento
    public RecorrenteDTO salvar(SalvarRecorrenteDTO salvarRecorrenteDTO) {
        log.info("Salvando a recorrente... - Descrição: {} - Tipo: {}", salvarRecorrenteDTO.descricao(), salvarRecorrenteDTO.tipo());
        contaRepository.travarSaldos();

        var hoje = LocalDate.now();
        var diaVencimento = diaDoVencimento(null, salvarRecorrenteDTO.proximoVencimento());
        var recorrente = recorrenteMapper.toEntity(salvarRecorrenteDTO, vinculos(salvarRecorrenteDTO), diaVencimento);

        prepararLancamentoAutomatico(recorrente, hoje);
        recorrenteRepository.save(recorrente);
        lancamentoRecorrenteService.lancar(recorrente, hoje);

        return toDTO(recorrente, hoje);
    }

    @Transactional
    @LimparCachesDeLancamento
    public RecorrenteDTO atualizar(UUID id, SalvarRecorrenteDTO salvarRecorrenteDTO) {
        log.info("Atualizando a recorrente... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var hoje = LocalDate.now();
        var recorrente = buscar(id);
        var diaVencimento = diaDoVencimento(recorrente.getDiaVencimento(), salvarRecorrenteDTO.proximoVencimento());

        recorrenteMapper.updateEntity(salvarRecorrenteDTO, vinculos(salvarRecorrenteDTO), diaVencimento, recorrente);
        prepararLancamentoAutomatico(recorrente, hoje);
        lancamentoRecorrenteService.lancar(recorrente, hoje);

        return toDTO(recorrente, hoje);
    }

    @Transactional
    @LimparCachesDeLancamento
    public void deletar(UUID id) {
        log.info("Deletando a recorrente... - ID: [{}]", id);
        recorrenteRepository.delete(buscar(id));
    }

    public Recorrente repetir(Lancamento lancamento, Frequencia frequencia) {
        log.info("Repetindo o lançamento... - Descrição: {} - Frequência: {}", lancamento.getDescricao(), frequencia);
        var hoje = LocalDate.now();
        var diaVencimento = (short) lancamento.getData().getDayOfMonth();
        var proximoVencimento = frequencia.ocorrenciaDesde(frequencia.proximaOcorrencia(lancamento.getData(), diaVencimento), hoje, diaVencimento);
        var recorrente = recorrenteMapper.toRecorrente(lancamento, frequencia, diaVencimento, proximoVencimento);

        recorrenteRepository.save(recorrente);
        lancamento.setRecorrente(recorrente);
        lancamentoRecorrenteService.lancar(recorrente, hoje);

        return recorrente;
    }

    private Recorrente buscar(UUID id) {
        return recorrenteRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Recorrente não encontrada! - ID: [{}]", id);
                    return new RecorrenteNaoEncontradaException("Recorrente não encontrada!");
                });
    }

    private List<RecorrenteDTO> listarOrdenadas(LocalDate hoje) {
        return recorrenteRepository.buscarComOrigemECategoria()
                .stream()
                .map(recorrente -> toDTO(recorrente, hoje))
                .sorted(Comparator.comparing((RecorrenteDTO recorrente) -> recorrente.situacao() != SituacaoRecorrente.ATIVO)
                        .thenComparing(RecorrenteDTO::proximoVencimento)
                        .thenComparing(RecorrenteDTO::descricao, TextoUtil.ORDEM_ALFABETICA))
                .toList();
    }

    private RecorrenteDTO toDTO(Recorrente recorrente, LocalDate hoje) {
        return recorrenteMapper.toDTO(recorrente, vencimentoAPartirDe(recorrente, hoje));
    }

    private VinculosLancamento vinculos(SalvarRecorrenteDTO salvarRecorrenteDTO) {
        var origem = buscarOrigem(salvarRecorrenteDTO.idOrigem(), salvarRecorrenteDTO.tipo());
        var categoria = salvarRecorrenteDTO.idCategoria() == null ? null : categoriaService.buscarDoTipo(salvarRecorrenteDTO.idCategoria(), TipoCategoria.valueOf(salvarRecorrenteDTO.tipo().name()));

        return VinculosLancamento.de(origem, categoria, null);
    }

    private OrigemLancamento buscarOrigem(UUID idOrigem, TipoRecorrente tipo) {
        var conta = contaRepository.findById(idOrigem);

        if (conta.isPresent()) return new OrigemLancamento(conta.get(), null);

        var cartao = cartaoRepository.findById(idOrigem)
                .orElseThrow(() -> {
                    log.error("Escolha a conta ou o cartão da recorrente!");
                    return new OrigemInexistenteException("Escolha a conta ou o cartão da recorrente!");
                });

        validarCartaoDeOrigem(cartao, tipo);

        return new OrigemLancamento(null, cartao);
    }

    private void validarCartaoDeOrigem(Cartao cartao, TipoRecorrente tipo) {
        if (tipo == TipoRecorrente.RECEITA && (cartao.getTipo() == TipoCartao.CREDITO || cartao.getTipo() == TipoCartao.DEBITO)) {
            log.error("Uma receita só entra em conta ou em cartão de vale!");
            throw new OrigemDeReceitaInvalidaException("Uma receita só entra em conta ou em cartão de vale!");
        }
    }

    private void prepararLancamentoAutomatico(Recorrente recorrente, LocalDate hoje) {
        if (Boolean.TRUE.equals(recorrente.getLancarAutomaticamente()) && recorrente.getCategoria() == null) {
            log.error("Escolha a categoria para a recorrente ser lançada automaticamente!");
            throw new CategoriaObrigatoriaException("Escolha a categoria para a recorrente ser lançada automaticamente!");
        }

        if (lancamentoRecorrenteService.lancaSozinha(recorrente)) {
            recorrente.setProximoVencimento(vencimentoAPartirDe(recorrente, hoje));
        }
    }

    private LocalDate vencimentoAPartirDe(Recorrente recorrente, LocalDate hoje) {
        return recorrente.getFrequencia().ocorrenciaDesde(recorrente.getProximoVencimento(), hoje, recorrente.getDiaVencimento());
    }

    private Short diaDoVencimento(Short diaAtual, LocalDate vencimento) {
        var mesmoDia = diaAtual != null && vencimento.getDayOfMonth() == Math.min(diaAtual, vencimento.lengthOfMonth());
        return mesmoDia ? diaAtual : (short) vencimento.getDayOfMonth();
    }

    private List<RecorrenteDTO> vencendoEmBreve(List<RecorrenteDTO> recorrentes, LocalDate hoje) {
        return recorrentes.stream()
                .filter(recorrente -> ativa(recorrente, TipoRecorrente.DESPESA))
                .filter(recorrente -> !recorrente.proximoVencimento().isAfter(hoje.plusDays(7)))
                .toList();
    }

    private boolean ativa(RecorrenteDTO recorrente, TipoRecorrente tipo) {
        return recorrente.tipo() == tipo && recorrente.situacao() == SituacaoRecorrente.ATIVO;
    }

    private BigDecimal somarPorMes(List<RecorrenteDTO> recorrentes, TipoRecorrente tipo) {
        return recorrentes.stream()
                .filter(recorrente -> ativa(recorrente, tipo))
                .map(this::valorPorMes)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal valorPorMes(RecorrenteDTO recorrente) {
        var valor = recorrente.valor();

        return switch (recorrente.frequencia()) {
            case SEMANAL -> valor.multiply(new BigDecimal("4.3452"));
            case QUINZENAL -> valor.multiply(new BigDecimal("2.1726"));
            case MENSAL -> valor;
            case BIMESTRAL -> porMes(valor, 2);
            case TRIMESTRAL -> porMes(valor, 3);
            case SEMESTRAL -> porMes(valor, 6);
            case ANUAL -> porMes(valor, 12);
        };
    }

    private BigDecimal porMes(BigDecimal valor, int meses) {
        return valor.divide(BigDecimal.valueOf(meses), 10, RoundingMode.HALF_UP);
    }
}