package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.StockMovement;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StockMovementResponseDTO(
        Long id,
        Long productId,
        String productCode,
        String productName,
        String unitOfMeasurement,
        String userName,
        String supplierName,
        Long purchaseRequestId,
        MovementType type,
        MotiveStockMovement motive,
        String reference,
        BigDecimal quantity,
        LocalDateTime createdAt
) {
    public static StockMovementResponseDTO from(StockMovement movement) {
        return new StockMovementResponseDTO(
                movement.getId(),
                movement.getProduct().getId(),
                movement.getProduct().getCode(),
                movement.getProduct().getName(),
                movement.getProduct().getUnitOfMeasurement(),
                movement.getUser().getName(),
                movement.getSupplier() != null ? movement.getSupplier().getName() : null,
                movement.getPurchaseRequest() != null ? movement.getPurchaseRequest().getId() : null,
                movement.getType(),
                movement.getMotive(),
                movement.getReference(),
                movement.getQuantity(),
                movement.getCreatedAt()
        );
    }
}
