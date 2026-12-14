package br.com.prismaapi.controller.dashboard;

import br.com.prismaapi.model.dto.dashboard.DashboardRequestDTO;
import br.com.prismaapi.model.dto.dashboard.DashboardResponseDTO;
import br.com.prismaapi.service.dashboard.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/dashboard")
public class DashboardController implements DashboardDocs {

    private final DashboardService dashboardService;

    @Override
    public ResponseEntity<DashboardResponseDTO> buscarResumo(DashboardRequestDTO dashboardRequestDTO) {
        return ResponseEntity.ok(dashboardService.resumir(dashboardRequestDTO));
    }
}