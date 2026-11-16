package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.dto.StockMovementResponseDTO;
import br.org.sesisenai.estoqueapi.entity.StockAuditDTO;
import br.org.sesisenai.estoqueapi.entity.StockMovement;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.service.StockMovementService;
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

    public StockMovementController(StockMovementService stockMovementService) {
        this.stockMovementService = stockMovementService;
    }

    @PostMapping
    public ResponseEntity<StockMovementResponseDTO> create(
            @Valid @RequestBody StockMovementRequestDTO dto,
            @AuthenticationPrincipal User loggedUser
    ){
        StockMovement movement = stockMovementService.create(dto, loggedUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponseDTO(movement));
    }

    @GetMapping
    public ResponseEntity<Page<StockMovementResponseDTO>> search(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) MovementType type,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<StockMovementResponseDTO> list = stockMovementService
                .search(productId, type, userId, from, to, page, size)
                .map(this::toResponseDTO);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<Page<StockMovementResponseDTO>> getByProduct(
        @PathVariable Long productId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        Page<StockMovementResponseDTO> result = stockMovementService.findAllByProductId(productId, page, size)
                .map(this::toResponseDTO);

        return ResponseEntity.ok(result);
    }

    @GetMapping("/audit")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<StockAuditDTO>> audit(){
        return ResponseEntity.ok(stockMovementService.auditStock());
    }



    private StockMovementResponseDTO toResponseDTO(StockMovement stockMovement){
        return new StockMovementResponseDTO(
                stockMovement.getId(),
                stockMovement.getProduct().getName(),
                stockMovement.getUser().getName(),
                stockMovement.getSupplier() != null ? stockMovement.getSupplier().getName() : null,
                stockMovement.getType(),
                stockMovement.getMotive(),
                stockMovement.getQuantity(),
                stockMovement.getCreatedAt()
        );
    }

}
