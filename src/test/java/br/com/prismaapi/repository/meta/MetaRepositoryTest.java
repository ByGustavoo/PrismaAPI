package br.com.prismaapi.repository.meta;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.SituacaoMeta;
import br.com.prismaapi.model.dto.meta.FiltroMetaRequestDTO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.OffsetDateTime;

@SpringBootTest
class MetaRepositoryTest extends AbstractTest {

    @Autowired
    private MetaRepository metaRepository;

    @Test
    void findAllTest() {
        Assertions.assertDoesNotThrow(() -> metaRepository.findAll(MetaSpecification.filtrar(new FiltroMetaRequestDTO(SituacaoMeta.ACOMPANHANDO, "Notebook"))));
    }

    @Test
    void findBySituacaoAndDataAtualizacaoBetweenOrderByDataAtualizacaoAscTest() {
        Assertions.assertDoesNotThrow(() -> metaRepository.findBySituacaoAndDataAtualizacaoBetweenOrderByDataAtualizacaoAsc(SituacaoMeta.COMPRADA, OffsetDateTime.now().minusYears(1), OffsetDateTime.now()));
    }
}