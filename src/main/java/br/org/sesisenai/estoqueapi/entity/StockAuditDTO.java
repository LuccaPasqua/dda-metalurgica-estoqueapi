package br.org.sesisenai.estoqueapi.entity;

import java.math.BigDecimal;

public record StockAuditDTO(
   Long productId,
   String productName,
   BigDecimal storedQuantity,
   BigDecimal calculatedQuantity,
   boolean consistent
) {
}
