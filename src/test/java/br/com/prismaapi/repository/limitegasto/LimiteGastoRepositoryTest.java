package br.com.prismaapi.repository.limitegasto;

import br.com.prismaapi.config.AbstractTest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class LimiteGastoRepositoryTest extends AbstractTest {

    @Autowired
    private LimiteGastoRepository limiteGastoRepository;

    @Test
    void findFirstByOrderByDataAtualizacaoAscTest() {
        Assertions.assertDoesNotThrow(() -> limiteGastoRepository.findFirstByOrderByDataAtualizacaoAsc());
    }
}