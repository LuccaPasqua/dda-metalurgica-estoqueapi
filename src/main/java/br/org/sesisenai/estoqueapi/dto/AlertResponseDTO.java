package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.Alert;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AlertResponseDTO(
        Long id,
        Long productId,
        String productCode,
        String productName,
        String unitOfMeasurement,
        BigDecimal minStockLevelAtTrigger,
        BigDecimal quantityAtTrigger,
        BigDecimal currentQuantity,
        BigDecimal minStockLevel,
        LocalDateTime resolvedAt,
        LocalDateTime triggeredAt
){
    public static AlertResponseDTO from(Alert alert) {
        return new AlertResponseDTO(
                alert.getId(),
                alert.getProduct().getId(),
                alert.getProduct().getCode(),
                alert.getProduct().getName(),
                alert.getProduct().getUnitOfMeasurement(),
                alert.getMinStockLevelAtTrigger(),
                alert.getQuantityAtTrigger(),
                alert.getProduct().getCurrentQuantity(),
                alert.getProduct().getMinStockLevel(),
                alert.getResolvedAt(),
                alert.getTriggeredAt()
        );
    }
}
