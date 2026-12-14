package br.com.prismaapi.controller.lancamento;

import br.com.prismaapi.model.dto.lancamento.FiltroLancamentoRequestDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoRequestDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoResponseDTO;
import br.com.prismaapi.model.dto.lancamento.PaginaLancamentosResponseDTO;
import br.com.prismaapi.service.lancamento.LancamentoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/lancamentos")
public class LancamentoController implements LancamentoDocs {

    private final LancamentoService lancamentoService;

    @Override
    public ResponseEntity<PaginaLancamentosResponseDTO> listarLancamentos(FiltroLancamentoRequestDTO filtroLancamentoRequestDTO) {
        return ResponseEntity.ok(lancamentoService.listar(filtroLancamentoRequestDTO));
    }

    @Override
    public ResponseEntity<LancamentoResponseDTO> buscarLancamento(UUID id) {
        return ResponseEntity.ok(lancamentoService.buscarPorId(id));
    }

    @Override
    public ResponseEntity<LancamentoResponseDTO> salvarLancamento(LancamentoRequestDTO lancamentoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lancamentoService.salvar(lancamentoRequestDTO));
    }

    @Override
    public ResponseEntity<LancamentoResponseDTO> atualizarLancamento(UUID id, LancamentoRequestDTO lancamentoRequestDTO) {
        return ResponseEntity.ok(lancamentoService.atualizar(id, lancamentoRequestDTO));
    }

    @Override
    public ResponseEntity<Void> deletarLancamento(UUID id) {
        lancamentoService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}