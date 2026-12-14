package br.com.prismaapi.service.limitegasto;

import br.com.prismaapi.enums.RegraDoLimite;
import br.com.prismaapi.model.dto.limitegasto.GastosDoMes;
import br.com.prismaapi.model.dto.limitegasto.LimiteDoMes;
import br.com.prismaapi.model.dto.limitegasto.LimiteGastoRequestDTO;
import br.com.prismaapi.model.dto.limitegasto.LimiteGastoResponseDTO;
import br.com.prismaapi.model.entity.limitegasto.LimiteGasto;
import br.com.prismaapi.model.mapper.limitegasto.LimiteGastoMapper;
import br.com.prismaapi.repository.limitegasto.LimiteGastoRepository;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class LimiteGastoService {

    private final LimiteGastoMapper limiteGastoMapper;
    private final GastosDoMesService gastosDoMesService;
    private final LimiteGastoRepository limiteGastoRepository;

    @Cacheable("dashboard")
    @Transactional(readOnly = true)
    public LimiteGastoResponseDTO buscar() {
        log.info("Buscando o limite de gastos...");
        return montar(limiteGasto());
    }

    @Transactional
    @CacheEvict(value = "dashboard", allEntries = true)
    public LimiteGastoResponseDTO atualizar(LimiteGastoRequestDTO limiteGastoRequestDTO) {
        log.info("Atualizando o limite de gastos... - Limite: {}", limiteGastoRequestDTO);

        var limiteGasto = limiteGasto();
        limiteGastoMapper.updateEntity(limiteGastoRequestDTO, limiteGasto);

        return montar(limiteGastoRepository.save(limiteGasto));
    }

    @Transactional(readOnly = true)
    public Optional<LimiteDoMes> doMes(GastosDoMes gastosDoMes) {
        var limiteGasto = limiteGasto();

        return Stream.concat(pelaRenda(limiteGasto, gastosDoMes).stream(), peloCostume(limiteGasto, gastosDoMes).stream())
                .min(Comparator.comparing(LimiteDoMes::valor));
    }

    private LimiteGastoResponseDTO montar(LimiteGasto limiteGasto) {
        var hoje = LocalDate.now();
        return limiteGastoMapper.toDTO(limiteGasto, gastosDoMesService.calcular(hoje), YearMonth.from(hoje).toString());
    }

    private Optional<LimiteDoMes> pelaRenda(LimiteGasto limiteGasto, GastosDoMes gastosDoMes) {
        if (!limiteGasto.getRendaAtiva() || gastosDoMes.renda() == null) return Optional.empty();

        return Optional.of(limite(RegraDoLimite.RENDA, limiteGasto.getPercentualRenda(), gastosDoMes.renda(), limiteGasto.getPercentualRenda()));
    }

    private Optional<LimiteDoMes> peloCostume(LimiteGasto limiteGasto, GastosDoMes gastosDoMes) {
        if (!limiteGasto.getCostumeAtivo() || gastosDoMes.costume() == null) return Optional.empty();

        return Optional.of(limite(RegraDoLimite.COSTUME, limiteGasto.getPercentualCostume(), gastosDoMes.costume(), 100 - limiteGasto.getPercentualCostume()));
    }

    private LimiteDoMes limite(RegraDoLimite regra, int percentual, BigDecimal base, int parte) {
        return new LimiteDoMes(regra, percentual, ValorUtil.dinheiro(base.multiply(BigDecimal.valueOf(parte)).movePointLeft(2)));
    }

    private LimiteGasto limiteGasto() {
        return limiteGastoRepository.findFirstByOrderByDataAtualizacaoAsc().orElseGet(this::padrao);
    }

    private LimiteGasto padrao() {
        return limiteGastoMapper.toEntity(new LimiteGastoRequestDTO(true, 80, true, 10));
    }
}