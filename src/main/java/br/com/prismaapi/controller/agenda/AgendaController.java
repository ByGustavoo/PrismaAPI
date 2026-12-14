package br.com.prismaapi.controller.agenda;

import br.com.prismaapi.model.dto.agenda.AgendaResponseDTO;
import br.com.prismaapi.service.agenda.AgendaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/agenda")
public class AgendaController implements AgendaDocs {

    private final AgendaService agendaService;

    @Override
    public ResponseEntity<AgendaResponseDTO> buscarAgenda(YearMonth mes) {
        return ResponseEntity.ok(agendaService.buscar(mes));
    }
}