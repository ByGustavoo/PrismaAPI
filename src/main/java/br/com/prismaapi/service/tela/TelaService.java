package br.com.prismaapi.service.tela;

import br.com.prismaapi.model.dto.tela.TelasOcultasRequestDTO;
import br.com.prismaapi.model.dto.tela.TelasOcultasResponseDTO;
import br.com.prismaapi.model.entity.telaoculta.TelaOculta;
import br.com.prismaapi.model.mapper.telaoculta.TelaOcultaMapper;
import br.com.prismaapi.repository.telaoculta.TelaOcultaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelaService {

    private final TelaOcultaMapper telaOcultaMapper;
    private final TelaOcultaRepository telaOcultaRepository;

    @Cacheable("telas-ocultas")
    @Transactional(readOnly = true)
    public TelasOcultasResponseDTO buscarOcultas() {
        log.info("Buscando as telas ocultas...");

        return new TelasOcultasResponseDTO(telaOcultaRepository.findAll()
                .stream()
                .map(TelaOculta::getTela)
                .sorted()
                .toList());
    }

    @Transactional
    @CacheEvict(value = "telas-ocultas", allEntries = true)
    public TelasOcultasResponseDTO atualizarOcultas(TelasOcultasRequestDTO telasOcultasRequestDTO) {
        log.info("Atualizando as telas ocultas... - Telas: {}", telasOcultasRequestDTO.telas());

        var telas = telasOcultasRequestDTO.telas()
                .stream()
                .distinct()
                .sorted()
                .toList();

        telaOcultaRepository.deleteAllInBatch();
        telaOcultaRepository.saveAll(telas.stream()
                .map(telaOcultaMapper::toEntity)
                .toList());

        return new TelasOcultasResponseDTO(telas);
    }
}