package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.DashboardResponseDTO;
import br.org.sesisenai.estoqueapi.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
@Tag(name = "Dashboard", description = "Indicadores do painel inicial.")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    @Operation(summary = "Totais do estoque, itens críticos/atenção e últimas movimentações")
    @ApiResponse(responseCode = "200", description = "Indicadores do painel.")
    public ResponseEntity<DashboardResponseDTO> summary() {
        return ResponseEntity.ok(dashboardService.summary());
    }
}
