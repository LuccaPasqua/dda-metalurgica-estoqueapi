package br.org.sesisenai.estoqueapi.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AlertResponseDTO(
        Long id,
        Long productId,
        String productName,
        BigDecimal minStockLevelAtTrigger,
        BigDecimal quantityAtTrigger,
        LocalDateTime resolvedAt,
        LocalDateTime triggeredAt
){
}
