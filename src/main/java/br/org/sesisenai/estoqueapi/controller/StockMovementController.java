package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.dto.StockMovementResponseDTO;
import br.org.sesisenai.estoqueapi.entity.StockAuditDTO;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.service.CsvExportService;
import br.org.sesisenai.estoqueapi.service.IdempotencyService;
import br.org.sesisenai.estoqueapi.service.StockMovementService;
import br.org.sesisenai.estoqueapi.service.StockMovementService.MovementFilter;
import br.org.sesisenai.estoqueapi.util.ResourceLocation;
import com.fasterxml.jackson.core.type.TypeReference;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

import static br.org.sesisenai.estoqueapi.config.ApiVersionConfig.API_V1;

@RestController
@RequestMapping("/movements")
@Tag(name = "Movimentações", description = "Entradas e saídas do estoque, histórico, exportação e auditoria do saldo.")
public class StockMovementController {

    private final StockMovementService stockMovementService;
    private final CsvExportService csvExportService;
    private final IdempotencyService idempotencyService;

    public StockMovementController(
            StockMovementService stockMovementService,
            CsvExportService csvExportService,
            IdempotencyService idempotencyService
    ) {
        this.stockMovementService = stockMovementService;
        this.csvExportService = csvExportService;
        this.idempotencyService = idempotencyService;
    }

    @PostMapping
    @Operation(summary = "Registra uma entrada ou saída e atualiza o saldo do produto (idempotente com Idempotency-Key)")
    @ApiResponse(responseCode = "201", description = "Movimentação registrada; o cabeçalho Location aponta para ela. "
            + "Se a mesma Idempotency-Key for reenviada, devolve a resposta original com Idempotent-Replayed: true.")
    public ResponseEntity<StockMovementResponseDTO> create(
            @Parameter(description = "Chave única da operação (ex.: um UUID). Reenviar a mesma chave não duplica a movimentação.",
                    example = "6f1c2a7e-3b9d-4f0a-9c55-2d8e1b7a4c10")
            @RequestHeader(value = IdempotencyService.HEADER, required = false) String idempotencyKey,
            @Valid @RequestBody StockMovementRequestDTO dto,
            @AuthenticationPrincipal User loggedUser
    ){
        return idempotencyService.execute(
                idempotencyKey, loggedUser, "POST " + API_V1 + "/movements", dto,
                new TypeReference<StockMovementResponseDTO>() {},
                () -> {
                    StockMovementResponseDTO response = StockMovementResponseDTO.from(stockMovementService.register(dto, loggedUser));
                    return ResponseEntity.created(ResourceLocation.of(response.id())).body(response);
                });
    }

    @GetMapping
    @Operation(summary = "Histórico de movimentações com filtros opcionais e paginação (mais recentes primeiro)")
    @ApiResponse(responseCode = "200", description = "Página de movimentações (size entre 1 e 100).")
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

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma movimentação pelo id")
    @ApiResponse(responseCode = "200", description = "Movimentação encontrada.")
    public ResponseEntity<StockMovementResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(StockMovementResponseDTO.from(stockMovementService.findById(id)));
    }

    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Exporta o histórico filtrado em CSV (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "200", description = "Arquivo CSV (text/csv).")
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

    @GetMapping("/audit")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Compara o saldo gravado com a soma das movimentações de cada produto (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "200", description = "Resultado da auditoria por produto.")
    public ResponseEntity<List<StockAuditDTO>> audit(){
        return ResponseEntity.ok(stockMovementService.auditStock());
    }
}
