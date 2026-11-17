package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.PurchaseRequest;
import br.org.sesisenai.estoqueapi.enums.StatusPurchaseRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PurchaseRequestResponseDTO(
        Long id,
        Long productId,
        String productCode,
        String productName,
        String unitOfMeasurement,
        Long supplierId,
        String supplierName,
        String createdBy,
        BigDecimal quantity,
        StatusPurchaseRequest status,
        LocalDateTime createdAt
) {
    public static PurchaseRequestResponseDTO from(PurchaseRequest request) {
        return new PurchaseRequestResponseDTO(
                request.getId(),
                request.getProduct().getId(),
                request.getProduct().getCode(),
                request.getProduct().getName(),
                request.getProduct().getUnitOfMeasurement(),
                request.getSupplier().getId(),
                request.getSupplier().getName(),
                request.getCreatedBy().getName(),
                request.getQuantity(),
                request.getStatus(),
                request.getCreatedAt()
        );
    }
}
