package br.com.prismaapi.service.recorrente;

import br.com.prismaapi.config.cache.LimparCachesDeLancamento;
import br.com.prismaapi.enums.Frequencia;
import br.com.prismaapi.enums.SituacaoRecorrente;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.enums.TipoCategoria;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.exceptions.OrigemDeReceitaInvalidaException;
import br.com.prismaapi.exceptions.OrigemInexistenteException;
import br.com.prismaapi.exceptions.RecorrenteNaoEncontradaException;
import br.com.prismaapi.model.dto.lancamento.OrigemLancamento;
import br.com.prismaapi.model.dto.lancamento.VinculosLancamento;
import br.com.prismaapi.model.dto.recorrente.HistoricoRecorrenteResponseDTO;
import br.com.prismaapi.model.dto.recorrente.MudancaPrecoRecorrenteResponseDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrenteRequestDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrenteResponseDTO;
import br.com.prismaapi.model.dto.recorrente.ResumoRecorrentesResponseDTO;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.recorrente.Recorrente;
import br.com.prismaapi.model.mapper.recorrente.RecorrenteMapper;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import br.com.prismaapi.service.categoria.CategoriaService;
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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
    private final HistoricoRecorrenteService historicoRecorrenteService;

    @Cacheable("recorrentes")
    @Transactional(readOnly = true)
    public ResumoRecorrentesResponseDTO resumir() {
        log.info("Resumindo as recorrentes...");
        var hoje = LocalDate.now();
        var recorrentes = listarOrdenadas(hoje);
        var aumentos = aumentosDasAssinaturas(recorrentes);

        return new ResumoRecorrentesResponseDTO(
                recorrentes,
                somarPorMes(recorrentes, TipoRecorrente.DESPESA),
                somarCustoAnual(recorrentes),
                somarPorMes(recorrentes, TipoRecorrente.RECEITA),
                vencendoEmBreve(recorrentes, hoje),
                aumentos.size(),
                ValorUtil.somarEmReais(aumentos.stream()));
    }

    @Transactional
    @LimparCachesDeLancamento
    public RecorrenteResponseDTO salvar(RecorrenteRequestDTO recorrenteRequestDTO) {
        log.info("Salvando a recorrente... - Descrição: {} - Tipo: {}", recorrenteRequestDTO.descricao(), recorrenteRequestDTO.tipo());
        contaRepository.travarSaldos();

        var hoje = LocalDate.now();
        var diaVencimento = diaDoVencimento(null, recorrenteRequestDTO.proximoVencimento());
        var recorrente = recorrenteMapper.toEntity(recorrenteRequestDTO, vinculos(recorrenteRequestDTO), diaVencimento);

        prepararLancamentoAutomatico(recorrente, hoje);
        recorrenteRepository.save(recorrente);
        lancamentoRecorrenteService.lancar(recorrente, hoje);

        return toDTO(recorrente, hoje, historicoRecorrenteService.montar(List.of(recorrente), hoje));
    }

    @Transactional
    @LimparCachesDeLancamento
    public RecorrenteResponseDTO atualizar(UUID id, RecorrenteRequestDTO recorrenteRequestDTO) {
        log.info("Atualizando a recorrente... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var hoje = LocalDate.now();
        var recorrente = buscar(id);
        var diaVencimento = diaDoVencimento(recorrente.getDiaVencimento(), recorrenteRequestDTO.proximoVencimento());

        recorrenteMapper.updateEntity(recorrenteRequestDTO, vinculos(recorrenteRequestDTO), diaVencimento, recorrente);
        prepararLancamentoAutomatico(recorrente, hoje);
        lancamentoRecorrenteService.lancar(recorrente, hoje);

        return toDTO(recorrente, hoje, historicoRecorrenteService.montar(List.of(recorrente), hoje));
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

    private List<RecorrenteResponseDTO> listarOrdenadas(LocalDate hoje) {
        var recorrentes = recorrenteRepository.buscarComOrigemECategoria();
        var historicos = historicoRecorrenteService.montar(recorrentes, hoje);

        return recorrentes.stream()
                .map(recorrente -> toDTO(recorrente, hoje, historicos))
                .sorted(Comparator.comparing((RecorrenteResponseDTO recorrente) -> recorrente.situacao() != SituacaoRecorrente.ATIVO)
                        .thenComparing(RecorrenteResponseDTO::proximoVencimento)
                        .thenComparing(RecorrenteResponseDTO::descricao, TextoUtil.ORDEM_ALFABETICA))
                .toList();
    }

    private RecorrenteResponseDTO toDTO(Recorrente recorrente, LocalDate hoje, Map<UUID, HistoricoRecorrenteResponseDTO> historicos) {
        return recorrenteMapper.toDTO(
                recorrente,
                vencimentoAPartirDe(recorrente, hoje),
                historicoRecorrenteService.ehAssinatura(recorrente),
                recorrente.getFrequencia().porAno(recorrente.getValor()),
                historicos.get(recorrente.getId()));
    }

    private VinculosLancamento vinculos(RecorrenteRequestDTO recorrenteRequestDTO) {
        var origem = buscarOrigem(recorrenteRequestDTO.idOrigem(), recorrenteRequestDTO.tipo());
        var categoria = recorrenteRequestDTO.idCategoria() == null ? null : categoriaService.buscarDoTipo(recorrenteRequestDTO.idCategoria(), TipoCategoria.valueOf(recorrenteRequestDTO.tipo().name()));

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

    private List<RecorrenteResponseDTO> vencendoEmBreve(List<RecorrenteResponseDTO> recorrentes, LocalDate hoje) {
        return recorrentes.stream()
                .filter(recorrente -> ativa(recorrente, TipoRecorrente.DESPESA))
                .filter(recorrente -> !recorrente.proximoVencimento().isAfter(hoje.plusDays(7)))
                .toList();
    }

    private boolean ativa(RecorrenteResponseDTO recorrente, TipoRecorrente tipo) {
        return recorrente.tipo() == tipo && recorrente.situacao() == SituacaoRecorrente.ATIVO;
    }

    private BigDecimal somarPorMes(List<RecorrenteResponseDTO> recorrentes, TipoRecorrente tipo) {
        return recorrentes.stream()
                .filter(recorrente -> ativa(recorrente, tipo))
                .map(recorrente -> recorrente.frequencia().porMes(recorrente.valor()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal somarCustoAnual(List<RecorrenteResponseDTO> recorrentes) {
        return ValorUtil.somarEmReais(recorrentes.stream()
                .filter(recorrente -> ativa(recorrente, TipoRecorrente.DESPESA))
                .map(RecorrenteResponseDTO::custoAnual));
    }

    private List<BigDecimal> aumentosDasAssinaturas(List<RecorrenteResponseDTO> recorrentes) {
        return recorrentes.stream()
                .filter(recorrente -> ativa(recorrente, TipoRecorrente.DESPESA) && recorrente.historico() != null)
                .map(recorrente -> aumentoPorAno(recorrente.historico().mudanca(), recorrente.frequencia()))
                .filter(Objects::nonNull)
                .toList();
    }

    private BigDecimal aumentoPorAno(MudancaPrecoRecorrenteResponseDTO mudanca, Frequencia frequencia) {
        return mudanca != null && mudanca.diferenca().signum() > 0 ? frequencia.porAno(mudanca.diferenca()) : null;
    }
}
