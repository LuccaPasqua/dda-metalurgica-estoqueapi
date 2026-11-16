package br.org.sesisenai.estoqueapi.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;


public record NotificationResponseDTO(
    Long id,
    Long alertId,
    Long productId,
    String productName,
    BigDecimal quantityAtTrigger,
    BigDecimal minStockLevelAtTrigger,
    boolean read,
    LocalDateTime sentAt
) {}