package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.dto.StockMovementResponseDTO;
import br.org.sesisenai.estoqueapi.entity.StockMovement;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.service.StockMovementService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.apache.coyote.Response;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<StockMovementResponseDTO> create(
            @Valid @RequestBody StockMovementRequestDTO dto,
            @AuthenticationPrincipal User loggedUser
    ){
        StockMovement movement = stockMovementService.create(dto, loggedUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponseDTO(movement));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<StockMovementResponseDTO>> getByProduct(@PathVariable Long productId) {
        List<StockMovementResponseDTO> list = stockMovementService.findAllByProductId(productId)
                .stream()
                .map(this::toResponseDTO)
                .toList();

        return ResponseEntity.ok(list);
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
