package br.com.prismaapi.controller.cartao;

import br.com.prismaapi.model.dto.cartao.CartaoRequestDTO;
import br.com.prismaapi.model.dto.cartao.CartaoResponseDTO;
import br.com.prismaapi.service.cartao.CartaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/cartoes")
public class CartaoController implements CartaoDocs {

    private final CartaoService cartaoService;

    @Override
    public ResponseEntity<List<CartaoResponseDTO>> listarCartoes() {
        return ResponseEntity.ok(cartaoService.listar());
    }

    @Override
    public ResponseEntity<CartaoResponseDTO> salvarCartao(CartaoRequestDTO cartaoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cartaoService.salvar(cartaoRequestDTO));
    }

    @Override
    public ResponseEntity<CartaoResponseDTO> atualizarCartao(UUID id, CartaoRequestDTO cartaoRequestDTO) {
        return ResponseEntity.ok(cartaoService.atualizar(id, cartaoRequestDTO));
    }

    @Override
    public ResponseEntity<Void> deletarCartao(UUID id) {
        cartaoService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}