package br.org.sesisenai.estoqueapi.dto;


import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PurchaseRequestResponseDTO(
        Long id,
        String productName,
        String supplierName, // Opcional (pode ser null dependendo do motivo)
        String createdBy,
        BigDecimal quantity,
        String status,
        LocalDateTime createdAt
    ) {
}
