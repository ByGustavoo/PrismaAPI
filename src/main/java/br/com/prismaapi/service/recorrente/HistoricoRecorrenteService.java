package br.com.prismaapi.service.recorrente;

import br.com.prismaapi.enums.Tendencia;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.model.dto.recorrente.CobrancaRecorrenteResponseDTO;
import br.com.prismaapi.model.dto.recorrente.HistoricoRecorrenteResponseDTO;
import br.com.prismaapi.model.dto.recorrente.MudancaPrecoRecorrenteResponseDTO;
import br.com.prismaapi.model.dto.recorrente.projection.CobrancaRecorrenteProjecao;
import br.com.prismaapi.model.dto.recorrente.projection.CobrancaSemRecorrenteProjecao;
import br.com.prismaapi.model.entity.recorrente.Recorrente;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.util.TextoUtil;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricoRecorrenteService {

    private final LancamentoRepository lancamentoRepository;
    private static final String CATEGORIA_ASSINATURAS = "Assinaturas";
    private static final int MESES_DO_HISTORICO = 12;

    public Map<UUID, HistoricoRecorrenteResponseDTO> montar(Collection<Recorrente> recorrentes, LocalDate hoje) {
        log.info("Montando o histórico das recorrentes... - Quantidade: {}", recorrentes.size());
        if (recorrentes.isEmpty()) return Map.of();

        var assinaturas = recorrentes.stream()
                .filter(this::ehAssinatura)
                .map(Recorrente::getId)
                .collect(Collectors.toSet());
        var inicio = hoje.minusMonths(MESES_DO_HISTORICO).plusDays(1);
        var cobrancas = new HashMap<UUID, List<CobrancaRecorrenteProjecao>>();

        lancamentoRepository.buscarCobrancasDasRecorrentes(idsDe(recorrentes), inicio, hoje)
                .forEach(cobranca -> cobrancas.computeIfAbsent(cobranca.idRecorrente(), _ -> new ArrayList<>()).add(cobranca));
        cobrancasPelaDescricao(recorrentes, inicio, hoje)
                .forEach(cobranca -> cobrancas.computeIfAbsent(cobranca.idRecorrente(), _ -> new ArrayList<>()).add(cobranca));

        return cobrancas.entrySet()
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey, cobrancasDaRecorrente -> analisar(emOrdem(cobrancasDaRecorrente.getValue()), assinaturas.contains(cobrancasDaRecorrente.getKey()))));
    }

    public boolean ehAssinatura(Recorrente recorrente) {
        return recorrente.getTipo() == TipoRecorrente.DESPESA
                && recorrente.getCategoria() != null
                && CATEGORIA_ASSINATURAS.equals(recorrente.getCategoria().getNome());
    }

    private List<CobrancaRecorrenteProjecao> cobrancasPelaDescricao(Collection<Recorrente> recorrentes, LocalDate inicio, LocalDate fim) {
        var porDescricao = recorrentes.stream()
                .collect(Collectors.groupingBy(recorrente -> chave(recorrente.getTipo().name(), recorrente.getDescricao())));
        var descricoes = recorrentes.stream()
                .map(recorrente -> TextoUtil.normalizar(recorrente.getDescricao()))
                .collect(Collectors.toSet());

        return lancamentoRepository.buscarCobrancasSemRecorrente(descricoes, inicio, fim)
                .stream()
                .flatMap(cobranca -> porDescricao.getOrDefault(chave(cobranca.tipo().name(), cobranca.descricao()), List.of())
                        .stream()
                        .map(recorrente -> daRecorrente(recorrente, cobranca)))
                .toList();
    }

    private String chave(String tipo, String descricao) {
        return tipo + ":" + TextoUtil.normalizar(descricao);
    }

    private CobrancaRecorrenteProjecao daRecorrente(Recorrente recorrente, CobrancaSemRecorrenteProjecao cobranca) {
        return new CobrancaRecorrenteProjecao(recorrente.getId(), cobranca.data(), cobranca.valor());
    }

    private List<CobrancaRecorrenteProjecao> emOrdem(List<CobrancaRecorrenteProjecao> cobrancas) {
        return cobrancas.stream()
                .sorted(Comparator.comparing(CobrancaRecorrenteProjecao::data))
                .toList();
    }

    private Set<UUID> idsDe(Collection<Recorrente> recorrentes) {
        return recorrentes.stream()
                .map(Recorrente::getId)
                .collect(Collectors.toSet());
    }

    private HistoricoRecorrenteResponseDTO analisar(List<CobrancaRecorrenteProjecao> cobrancas, boolean assinatura) {
        var valores = cobrancas.stream().map(CobrancaRecorrenteProjecao::valor).toList();
        var total = ValorUtil.somarEmReais(valores.stream());
        var primeiro = valores.getFirst();
        var ultimo = valores.getLast();
        var variacao = ultimo.subtract(primeiro);

        return new HistoricoRecorrenteResponseDTO(
                cobrancas.stream().map(cobranca -> new CobrancaRecorrenteResponseDTO(cobranca.data(), cobranca.valor())).toList(),
                valores.size(),
                total,
                primeiro,
                ultimo,
                Collections.min(valores),
                Collections.max(valores),
                total.divide(BigDecimal.valueOf(valores.size()), 2, RoundingMode.HALF_UP),
                variacao,
                percentual(variacao, primeiro),
                tendencia(variacao),
                assinatura ? ultimaMudanca(cobrancas) : null);
    }

    private MudancaPrecoRecorrenteResponseDTO ultimaMudanca(List<CobrancaRecorrenteProjecao> cobrancas) {
        var efetivas = semCobrancasIsoladas(cobrancas);

        for (var indice = efetivas.size() - 1; indice > 0; indice--) {
            var anterior = efetivas.get(indice - 1).valor();
            var atual = efetivas.get(indice);

            if (atual.valor().compareTo(anterior) != 0) return mudanca(anterior, atual);
        }

        return null;
    }

    private List<CobrancaRecorrenteProjecao> semCobrancasIsoladas(List<CobrancaRecorrenteProjecao> cobrancas) {
        var efetivas = new ArrayList<CobrancaRecorrenteProjecao>();

        for (var indice = 0; indice < cobrancas.size(); indice++) {
            if (!isolada(cobrancas, indice)) efetivas.add(cobrancas.get(indice));
        }

        return efetivas;
    }

    private boolean isolada(List<CobrancaRecorrenteProjecao> cobrancas, int indice) {
        if (indice == 0 || indice == cobrancas.size() - 1) return false;

        var anterior = cobrancas.get(indice - 1).valor();
        var seguinte = cobrancas.get(indice + 1).valor();

        return anterior.compareTo(seguinte) == 0 && cobrancas.get(indice).valor().compareTo(anterior) != 0;
    }

    private MudancaPrecoRecorrenteResponseDTO mudanca(BigDecimal anterior, CobrancaRecorrenteProjecao atual) {
        var diferenca = atual.valor().subtract(anterior);

        return new MudancaPrecoRecorrenteResponseDTO(anterior, atual.valor(), diferenca, percentual(diferenca, anterior), atual.data());
    }

    private BigDecimal percentual(BigDecimal diferenca, BigDecimal base) {
        if (base.signum() == 0) return null;

        return diferenca.multiply(BigDecimal.valueOf(100)).divide(base, 2, RoundingMode.HALF_UP);
    }

    private Tendencia tendencia(BigDecimal variacao) {
        if (variacao.signum() == 0) return Tendencia.ESTAVEL;

        return variacao.signum() > 0 ? Tendencia.ALTA : Tendencia.BAIXA;
    }
}
