package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.enums.StockStatus;

import java.math.BigDecimal;

// Uma linha do relatório de reposição (necessidade de compra).
public record ReplenishmentItemDTO(
        Long productId,
        String code,
        String name,
        String unitOfMeasurement,
        BigDecimal currentQuantity,
        BigDecimal minStockLevel,
        StockStatus status,
        BigDecimal targetQuantity,
        BigDecimal openPurchaseQuantity,
        BigDecimal suggestedQuantity,
        BigDecimal unitCost,
        BigDecimal estimatedCost,
        Long supplierId,
        String supplierName,
        String supplierContact,
        SupplierSource supplierSource
) {
    // De onde veio a sugestão de fornecedor.
    public enum SupplierSource {
        PREFERRED,      // cadastrado na pastilha
        LAST_PURCHASE   // fornecedor da última entrada registrada
    }
}
