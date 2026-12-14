package br.com.prismaapi.model.dto.recorrente;

import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.recorrente.Recorrente;
import br.com.prismaapi.util.TextoUtil;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RecorrentesLancadas(

        Map<UUID, List<LocalDate>> recorrentes,

        Map<String, List<LocalDate>> descricoes

) {

    public static RecorrentesLancadas de(TipoLancamento tipo, Collection<Lancamento> lancamentos) {
        var recorrentes = new HashMap<UUID, List<LocalDate>>();
        var descricoes = new HashMap<String, List<LocalDate>>();

        lancamentos.stream()
                .filter(lancamento -> lancamento.getTipo() == tipo)
                .forEach(lancamento -> {
                    if (lancamento.getRecorrente() != null) {
                        recorrentes.computeIfAbsent(lancamento.getRecorrente().getId(), _ -> new ArrayList<>()).add(lancamento.getData());
                    } else {
                        descricoes.computeIfAbsent(TextoUtil.normalizar(lancamento.getDescricao()), _ -> new ArrayList<>()).add(lancamento.getData());
                    }
                });

        return new RecorrentesLancadas(recorrentes, descricoes);
    }

    public boolean contem(Recorrente recorrente, LocalDate vencimento) {
        return naMesmaOcorrencia(recorrente, vencimento, recorrentes.getOrDefault(recorrente.getId(), List.of()))
                || naMesmaOcorrencia(recorrente, vencimento, descricoes.getOrDefault(TextoUtil.normalizar(recorrente.getDescricao()), List.of()));
    }

    private boolean naMesmaOcorrencia(Recorrente recorrente, LocalDate vencimento, List<LocalDate> datas) {
        return datas.stream().anyMatch(data -> recorrente.getFrequencia().mesmaOcorrencia(data, vencimento));
    }
}