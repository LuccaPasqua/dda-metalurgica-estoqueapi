package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.ConsumptionReportDTO;
import br.org.sesisenai.estoqueapi.dto.ReplenishmentItemDTO;
import br.org.sesisenai.estoqueapi.service.CsvExportService;
import br.org.sesisenai.estoqueapi.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@Tag(name = "Relatórios", description = "Consumo, necessidade de reposição e exportação em CSV.")
public class ReportController {

    private final ReportService reportService;
    private final CsvExportService csvExportService;

    public ReportController(ReportService reportService, CsvExportService csvExportService) {
        this.reportService = reportService;
        this.csvExportService = csvExportService;
    }

    @GetMapping("/consumption")
    @Operation(summary = "Consumo por pastilha no período (padrão: últimos 30 dias)")
    @ApiResponse(responseCode = "200", description = "Relatório de consumo.")
    public ResponseEntity<ConsumptionReportDTO> consumption(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(reportService.consumption(from, to));
    }

    @GetMapping("/consumption/export")
    @Operation(summary = "Exporta o relatório de consumo em CSV")
    @ApiResponse(responseCode = "200", description = "Arquivo CSV (text/csv).")
    public ResponseEntity<byte[]> exportConsumption(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        ConsumptionReportDTO report = reportService.consumption(from, to);
        return csvExportService.consumption(report)
                .toResponse("consumo-" + report.from() + "-a-" + report.to() + ".csv");
    }

    @GetMapping("/replenishment")
    @Operation(summary = "Itens críticos e em atenção com a quantidade sugerida de compra")
    @ApiResponse(responseCode = "200", description = "Sugestão de reposição.")
    public ResponseEntity<List<ReplenishmentItemDTO>> replenishment() {
        return ResponseEntity.ok(reportService.replenishment());
    }

    @GetMapping("/replenishment/export")
    @Operation(summary = "Exporta a sugestão de reposição em CSV")
    @ApiResponse(responseCode = "200", description = "Arquivo CSV (text/csv).")
    public ResponseEntity<byte[]> exportReplenishment() {
        return csvExportService.replenishment(reportService.replenishment())
                .toResponse("reposicao-" + LocalDate.now() + ".csv");
    }
}
