package br.com.prismaapi.service.aviso;

import br.com.prismaapi.exceptions.RequisicaoInvalidaException;
import br.com.prismaapi.model.dto.aviso.PreferenciasAvisosDTO;
import br.com.prismaapi.model.entity.preferenciasavisos.PreferenciasAvisos;
import br.com.prismaapi.model.mapper.preferenciasavisos.PreferenciasAvisosMapper;
import br.com.prismaapi.repository.preferenciasavisos.PreferenciasAvisosRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PreferenciasAvisosService {

    private final PreferenciasAvisosMapper preferenciasAvisosMapper;
    private final PreferenciasAvisosRepository preferenciasAvisosRepository;

    @Cacheable("preferencias-avisos")
    @Transactional(readOnly = true)
    public PreferenciasAvisosDTO buscar() {
        log.info("Buscando as preferências dos avisos...");
        return preferenciasAvisosMapper.toDTO(preferencias());
    }

    @Transactional
    @CacheEvict(value = {"avisos", "preferencias-avisos"}, allEntries = true)
    public PreferenciasAvisosDTO atualizar(PreferenciasAvisosDTO preferenciasAvisosDTO) {
        log.info("Atualizando as preferências dos avisos... - Preferências: {}", preferenciasAvisosDTO);
        validar(preferenciasAvisosDTO);

        var preferencias = preferencias();
        preferenciasAvisosMapper.updateEntity(preferenciasAvisosDTO, preferencias);

        return preferenciasAvisosMapper.toDTO(preferenciasAvisosRepository.save(preferencias));
    }

    private PreferenciasAvisos preferencias() {
        return preferenciasAvisosRepository.buscarComTiposDesligados()
                .stream()
                .findFirst()
                .orElseGet(this::padrao);
    }

    private PreferenciasAvisos padrao() {
        return preferenciasAvisosMapper.toEntity(new PreferenciasAvisosDTO(List.of(), 15, 70, 30, 30));
    }

    private void validar(PreferenciasAvisosDTO preferenciasAvisosDTO) {
        if (!Set.of(3, 7, 15, 30).contains(preferenciasAvisosDTO.diasAntecedencia())) {
            log.warn("Escolha uma antecedência de 3, 7, 15 ou 30 dias!");
            throw new RequisicaoInvalidaException("Escolha uma antecedência de 3, 7, 15 ou 30 dias!");
        }

        if (!Set.of(70, 80, 90).contains(preferenciasAvisosDTO.percentualLimiteCartao())) {
            log.warn("Escolha um limite do cartão de 70%, 80% ou 90%!");
            throw new RequisicaoInvalidaException("Escolha um limite do cartão de 70%, 80% ou 90%!");
        }

        if (!Set.of(15, 30, 60).contains(preferenciasAvisosDTO.diasLembreteInvestimento())) {
            log.warn("Escolha um lembrete de investimentos de 15, 30 ou 60 dias!");
            throw new RequisicaoInvalidaException("Escolha um lembrete de investimentos de 15, 30 ou 60 dias!");
        }

        if (!Set.of(7, 15, 30).contains(preferenciasAvisosDTO.diasLembreteMeta())) {
            log.warn("Escolha um lembrete de metas de 7, 15 ou 30 dias!");
            throw new RequisicaoInvalidaException("Escolha um lembrete de metas de 7, 15 ou 30 dias!");
        }
    }
}