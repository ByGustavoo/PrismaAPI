package br.com.prismaapi.service.aviso;

import br.com.prismaapi.enums.EstadoAviso;
import br.com.prismaapi.enums.TipoAviso;
import br.com.prismaapi.exceptions.AvisoNaoEncontradoException;
import br.com.prismaapi.model.dto.aviso.AdiarAvisoRequestDTO;
import br.com.prismaapi.model.dto.aviso.AvisoResponseDTO;
import br.com.prismaapi.model.entity.leituraaviso.LeituraAviso;
import br.com.prismaapi.model.mapper.leituraaviso.LeituraAvisoMapper;
import br.com.prismaapi.repository.leituraaviso.LeituraAvisoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AvisoService {

    private final LeituraAvisoMapper leituraAvisoMapper;
    private final LeituraAvisoRepository leituraAvisoRepository;
    private final DerivacaoAvisosService derivacaoAvisosService;
    private static final Set<TipoAviso> DATADOS_HOJE = Set.of(TipoAviso.LIMITE_CARTAO, TipoAviso.ORCAMENTO_NO_LIMITE);

    @Transactional(readOnly = true)
    public List<AvisoResponseDTO> listar() {
        log.info("Listando os avisos... - Data: {}", LocalDate.now());
        var hoje = LocalDate.now();
        var leituras = leiturasPorChave();

        return derivacaoAvisosService.derivar(hoje)
                .stream()
                .map(aviso -> comEstado(aviso, leituras.get(aviso.id()), hoje))
                .toList();
    }

    @Transactional
    public AvisoResponseDTO salvarLeitura(String id) {
        log.info("Marcando o aviso como lido... - ID: {}", id);
        var aviso = encontrar(id);
        var leitura = gravar(aviso, null);

        return comEstado(aviso, leitura, LocalDate.now());
    }

    @Transactional
    public AvisoResponseDTO salvarAdiamento(String id, AdiarAvisoRequestDTO adiarAvisoRequestDTO) {
        log.info("Adiando o aviso... - ID: {} - Dias: {}", id, adiarAvisoRequestDTO.dias());
        var hoje = LocalDate.now();
        var aviso = encontrar(id);
        var leitura = gravar(aviso, hoje.plusDays(adiarAvisoRequestDTO.dias()));

        return comEstado(aviso, leitura, hoje);
    }

    @Transactional
    public void deletarLeitura(String id) {
        log.info("Devolvendo o aviso aos novos... - ID: {}", id);
        leituraAvisoRepository.findByChave(id).ifPresent(leituraAvisoRepository::delete);
    }

    @Transactional
    public List<AvisoResponseDTO> salvarLeituras() {
        log.info("Marcando todos os avisos novos como lidos...");
        var hoje = LocalDate.now();
        var avisos = derivacaoAvisosService.derivar(hoje);
        var leituras = leiturasPorChave();

        var resultado = avisos.stream()
                .map(aviso -> lerSeNovo(aviso, leituras.get(aviso.id()), hoje))
                .toList();

        limparLeiturasAntigas(avisos);

        return resultado;
    }

    @Transactional
    public void deletarLeituras() {
        log.info("Devolvendo todos os avisos aos novos...");
        leituraAvisoRepository.deleteAllInBatch();
    }

    private Map<String, LeituraAviso> leiturasPorChave() {
        return leituraAvisoRepository.findAll()
                .stream()
                .collect(Collectors.toMap(LeituraAviso::getChave, Function.identity()));
    }

    private AvisoResponseDTO encontrar(String id) {
        return derivacaoAvisosService.derivar(LocalDate.now())
                .stream()
                .filter(aviso -> aviso.id().equals(id))
                .findFirst()
                .orElseThrow(() -> {
                    log.warn("Aviso não encontrado! - ID: [{}]", id);
                    return new AvisoNaoEncontradoException("Este aviso já não existe: a situação que o gerou foi resolvida!");
                });
    }

    private LeituraAviso gravar(AvisoResponseDTO aviso, LocalDate fimDoAdiamento) {
        return gravar(aviso, leituraAvisoRepository.findByChave(aviso.id()).orElse(null), fimDoAdiamento);
    }

    private LeituraAviso gravar(AvisoResponseDTO aviso, LeituraAviso existente, LocalDate fimDoAdiamento) {
        var leitura = existente != null ? existente : new LeituraAviso();

        leituraAvisoMapper.updateEntity(aviso.id(), assinatura(aviso), fimDoAdiamento, leitura);

        return leituraAvisoRepository.save(leitura);
    }

    private AvisoResponseDTO lerSeNovo(AvisoResponseDTO aviso, LeituraAviso leitura, LocalDate hoje) {
        var atual = comEstado(aviso, leitura, hoje);
        return atual.estado() == EstadoAviso.NOVO ? comEstado(aviso, gravar(aviso, leitura, null), hoje) : atual;
    }

    private void limparLeiturasAntigas(List<AvisoResponseDTO> avisos) {
        if (avisos.isEmpty()) {
            leituraAvisoRepository.deleteAllInBatch();
            return;
        }

        leituraAvisoRepository.deletarForaDe(avisos.stream().map(AvisoResponseDTO::id).toList());
    }

    private AvisoResponseDTO comEstado(AvisoResponseDTO aviso, LeituraAviso leitura, LocalDate hoje) {
        if (leitura == null || !leitura.getAssinatura().equals(assinatura(aviso))) return aviso;

        var fimDoAdiamento = leitura.getDataFimAdiamento();

        if (fimDoAdiamento == null) return aviso.comEstado(EstadoAviso.LIDO, null);

        return fimDoAdiamento.isAfter(hoje) ? aviso.comEstado(EstadoAviso.ADIADO, fimDoAdiamento) : aviso;
    }

    private String assinatura(AvisoResponseDTO aviso) {
        var data = DATADOS_HOJE.contains(aviso.tipo()) ? "" : aviso.data().toString();
        var valor = aviso.valor() != null ? aviso.valor().stripTrailingZeros().toPlainString() : "";

        return aviso.severidade() + "|" + data + "|" + valor;
    }
}