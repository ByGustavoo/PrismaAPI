package br.com.prismaapi.service.aviso;

import br.com.prismaapi.model.dto.aviso.PreferenciasAvisosRequestDTO;
import br.com.prismaapi.model.dto.aviso.PreferenciasAvisosResponseDTO;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class PreferenciasAvisosService {

    private final PreferenciasAvisosMapper preferenciasAvisosMapper;
    private final PreferenciasAvisosRepository preferenciasAvisosRepository;

    @Cacheable("preferencias-avisos")
    @Transactional(readOnly = true)
    public PreferenciasAvisosResponseDTO buscar() {
        log.info("Buscando as preferências dos avisos...");
        return preferenciasAvisosMapper.toDTO(preferencias());
    }

    @Transactional
    @CacheEvict(value = {"avisos", "preferencias-avisos"}, allEntries = true)
    public PreferenciasAvisosResponseDTO atualizar(PreferenciasAvisosRequestDTO preferenciasAvisosRequestDTO) {
        log.info("Atualizando as preferências dos avisos... - Preferências: {}", preferenciasAvisosRequestDTO);

        var preferencias = preferencias();
        preferenciasAvisosMapper.updateEntity(preferenciasAvisosRequestDTO, preferencias);

        return preferenciasAvisosMapper.toDTO(preferenciasAvisosRepository.save(preferencias));
    }

    private PreferenciasAvisos preferencias() {
        return preferenciasAvisosRepository.buscarComTiposDesligados()
                .stream()
                .findFirst()
                .orElseGet(this::padrao);
    }

    private PreferenciasAvisos padrao() {
        return preferenciasAvisosMapper.toEntity(new PreferenciasAvisosRequestDTO(List.of(), 15, 70, 30, 30));
    }
}