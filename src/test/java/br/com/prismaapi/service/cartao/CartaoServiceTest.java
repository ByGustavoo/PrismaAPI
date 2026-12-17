package br.com.prismaapi.service.cartao;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.Situacao;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.exceptions.CartaoInexistenteException;
import br.com.prismaapi.exceptions.CartaoNaoAceitaParcelamentoException;
import br.com.prismaapi.model.dto.cartao.CartaoRequestDTO;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.UUID;

@SpringBootTest
class CartaoServiceTest extends AbstractTest {

    @Autowired
    private CartaoService cartaoService;

    @Autowired
    private CartaoRepository cartaoRepository;

    @Test
    void listarTest() {
        var cartoes = Assertions.assertDoesNotThrow(() -> cartaoService.listar());
        Assertions.assertNotNull(cartoes);
    }

    @Test
    void salvarTest() {
        var cartaoRequestDTO = new CartaoRequestDTO(
                "Aurora Black",
                "Banco Aurora",
                TipoCartao.CREDITO,
                Situacao.ATIVO,
                "Mastercard",
                "5566",
                new BigDecimal("8000.00"),
                (short) 5,
                (short) 12,
                null,
                null);

        var cartao = Assertions.assertDoesNotThrow(() -> cartaoService.salvar(cartaoRequestDTO));
        Assertions.assertNotNull(cartao);
    }

    @Test
    void atualizarTest() {
        var idCartao = buscar(cartaoRepository, cartao -> cartao.getNome().equals("Cartão antigo")).getId();

        var cartaoRequestDTO = new CartaoRequestDTO(
                "Cartão antigo",
                "Banco Horizonte",
                TipoCartao.CREDITO,
                Situacao.INATIVO,
                "Visa",
                "0055",
                new BigDecimal("2500.00"),
                (short) 10,
                (short) 17,
                null,
                null);

        var cartao = Assertions.assertDoesNotThrow(() -> cartaoService.atualizar(idCartao, cartaoRequestDTO));
        Assertions.assertNotNull(cartao);
    }

    @Test
    void deletarTest() {
        var idCartao = buscar(cartaoRepository, cartao -> cartao.getNome().equals("Cartão antigo")).getId();

        Assertions.assertDoesNotThrow(() -> cartaoService.deletar(idCartao));
    }

    @Test
    void buscarDeCreditoTest() {
        var idCredito = buscar(cartaoRepository, cartao -> cartao.getNome().equals("Aurora Platinum")).getId();
        var idDebito = buscar(cartaoRepository, cartao -> cartao.getNome().equals("Aurora Débito")).getId();

        var cartao = Assertions.assertDoesNotThrow(() -> cartaoService.buscarDeCredito(idCredito));
        Assertions.assertEquals(TipoCartao.CREDITO, cartao.getTipo());
        Assertions.assertThrows(CartaoNaoAceitaParcelamentoException.class, () -> cartaoService.buscarDeCredito(idDebito));
        Assertions.assertThrows(CartaoInexistenteException.class, () -> cartaoService.buscarDeCredito(UUID.randomUUID()));
    }
}