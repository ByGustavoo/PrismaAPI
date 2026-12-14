package br.com.prismaapi.controller.investimento;

import br.com.prismaapi.model.dto.investimento.AcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.AporteInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.AtualizarInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.CarteiraResponseDTO;
import br.com.prismaapi.model.dto.investimento.CompraAcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.CotacaoAcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.ExtratoInvestimentoResponseDTO;
import br.com.prismaapi.model.dto.investimento.InvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.InvestimentoResponseDTO;
import br.com.prismaapi.model.dto.investimento.ResgateInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.SaldoInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.VendaAcaoRequestDTO;
import br.com.prismaapi.service.investimento.InvestimentoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/investimentos")
public class InvestimentoController implements InvestimentoDocs {

    private final InvestimentoService investimentoService;

    @Override
    public ResponseEntity<CarteiraResponseDTO> buscarCarteira() {
        return ResponseEntity.ok(investimentoService.resumirCarteira());
    }

    @Override
    public ResponseEntity<ExtratoInvestimentoResponseDTO> buscarExtrato(UUID id) {
        return ResponseEntity.ok(investimentoService.buscarExtrato(id));
    }

    @Override
    public ResponseEntity<InvestimentoResponseDTO> salvarInvestimento(InvestimentoRequestDTO investimentoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investimentoService.salvar(investimentoRequestDTO));
    }

    @Override
    public ResponseEntity<InvestimentoResponseDTO> salvarAcao(AcaoRequestDTO acaoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investimentoService.salvarAcao(acaoRequestDTO));
    }

    @Override
    public ResponseEntity<InvestimentoResponseDTO> salvarAporte(UUID id, AporteInvestimentoRequestDTO aporteInvestimentoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investimentoService.salvarAporte(id, aporteInvestimentoRequestDTO));
    }

    @Override
    public ResponseEntity<InvestimentoResponseDTO> salvarResgate(UUID id, ResgateInvestimentoRequestDTO resgateInvestimentoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investimentoService.salvarResgate(id, resgateInvestimentoRequestDTO));
    }

    @Override
    public ResponseEntity<InvestimentoResponseDTO> salvarSaldo(UUID id, SaldoInvestimentoRequestDTO saldoInvestimentoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investimentoService.salvarSaldo(id, saldoInvestimentoRequestDTO));
    }

    @Override
    public ResponseEntity<InvestimentoResponseDTO> salvarCompra(UUID id, CompraAcaoRequestDTO compraAcaoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investimentoService.salvarCompra(id, compraAcaoRequestDTO));
    }

    @Override
    public ResponseEntity<InvestimentoResponseDTO> salvarVenda(UUID id, VendaAcaoRequestDTO vendaAcaoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investimentoService.salvarVenda(id, vendaAcaoRequestDTO));
    }

    @Override
    public ResponseEntity<InvestimentoResponseDTO> salvarCotacao(UUID id, CotacaoAcaoRequestDTO cotacaoAcaoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(investimentoService.salvarCotacao(id, cotacaoAcaoRequestDTO));
    }

    @Override
    public ResponseEntity<InvestimentoResponseDTO> atualizarInvestimento(UUID id, AtualizarInvestimentoRequestDTO atualizarInvestimentoRequestDTO) {
        return ResponseEntity.ok(investimentoService.atualizar(id, atualizarInvestimentoRequestDTO));
    }

    @Override
    public ResponseEntity<Void> deletarInvestimento(UUID id) {
        investimentoService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}