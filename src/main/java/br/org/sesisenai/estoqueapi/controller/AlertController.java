package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.AlertResponseDTO;
import br.org.sesisenai.estoqueapi.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/alerts")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@Tag(name = "Alertas", description = "Alertas de estoque mínimo (ADMIN/MANAGER).")
public class AlertController {
    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    @Operation(summary = "Lista todos os alertas")
    @ApiResponse(responseCode = "200", description = "Lista de alertas.")
    public ResponseEntity<List<AlertResponseDTO>> findAll(){
        List<AlertResponseDTO> list = alertService.findAll()
                .stream()
                .map(AlertResponseDTO::from)
                .toList();

        return ResponseEntity.ok(list);
    }

    @GetMapping("/active")
    @Operation(summary = "Lista os alertas ainda ativos")
    @ApiResponse(responseCode = "200", description = "Alertas ativos.")
    public ResponseEntity<List<AlertResponseDTO>> findActiveAlerts() {
        List <AlertResponseDTO> list = alertService.findActiveAlerts()
                .stream()
                .map(AlertResponseDTO::from)
                .toList();

        return ResponseEntity.ok(list);
    }

    @GetMapping("/count-active")
    @Operation(summary = "Quantidade de alertas ativos")
    @ApiResponse(responseCode = "200", description = "Total de alertas ativos.")
    public ResponseEntity<Long> countActive(){
        return ResponseEntity.ok(alertService.countActiveAlerts());
    }
}
