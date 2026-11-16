package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.dto.StockMovementResponseDTO;
import br.org.sesisenai.estoqueapi.entity.StockAuditDTO;
import br.org.sesisenai.estoqueapi.entity.StockMovement;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.service.CsvExportService;
import br.org.sesisenai.estoqueapi.service.StockMovementService;
import br.org.sesisenai.estoqueapi.service.StockMovementService.MovementFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/movements")
@Tag(name="Movimentações", description="Gerenciamento das movimentações.")
public class StockMovementController {

    private final StockMovementService stockMovementService;
    private final CsvExportService csvExportService;

    public StockMovementController(StockMovementService stockMovementService, CsvExportService csvExportService) {
        this.stockMovementService = stockMovementService;
        this.csvExportService = csvExportService;
    }

    @PostMapping
    public ResponseEntity<StockMovementResponseDTO> create(
            @Valid @RequestBody StockMovementRequestDTO dto,
            @AuthenticationPrincipal User loggedUser
    ){
        StockMovement movement = stockMovementService.register(dto, loggedUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(StockMovementResponseDTO.from(movement));
    }

    @GetMapping
    @Operation(summary = "Histórico de movimentações com filtros opcionais e paginação")
    public ResponseEntity<Page<StockMovementResponseDTO>> search(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) MovementType type,
            @RequestParam(required = false) MotiveStockMovement motive,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        MovementFilter filter = new MovementFilter(productId, type, motive, userId, q, from, to);
        Page<StockMovementResponseDTO> list = stockMovementService.search(filter, page, size)
                .map(StockMovementResponseDTO::from);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Exporta o histórico filtrado em CSV (relatório de movimentação)")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) MovementType type,
            @RequestParam(required = false) MotiveStockMovement motive,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        MovementFilter filter = new MovementFilter(productId, type, motive, userId, q, from, to);
        return csvExportService.movements(stockMovementService.searchForExport(filter))
                .toResponse("movimentacoes-" + LocalDate.now() + ".csv");
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<Page<StockMovementResponseDTO>> getByProduct(
        @PathVariable Long productId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        Page<StockMovementResponseDTO> result = stockMovementService.findAllByProductId(productId, page, size)
                .map(StockMovementResponseDTO::from);

        return ResponseEntity.ok(result);
    }

    @GetMapping("/audit")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Compara o saldo gravado com a soma das movimentações de cada produto")
    public ResponseEntity<List<StockAuditDTO>> audit(){
        return ResponseEntity.ok(stockMovementService.auditStock());
    }
}
