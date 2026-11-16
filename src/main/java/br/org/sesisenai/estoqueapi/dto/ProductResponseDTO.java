package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.enums.StockStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponseDTO(
        Long id,
        String name,
        String description,
        String code,
        String unitOfMeasurement,
        BigDecimal unitCost,
        BigDecimal minStockLevel,
        Long manufacturerId,
        String manufacturerName,
        LocalDateTime createdAt,
        BigDecimal currentQuantity,
        StockStatus status,
        BigDecimal stockValue,
        Long preferredSupplierId,
        String preferredSupplierName
) {
    public static ProductResponseDTO from(Product product) {
        BigDecimal quantity = product.getCurrentQuantity() != null ? product.getCurrentQuantity() : BigDecimal.ZERO;

        return new ProductResponseDTO(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getCode(),
                product.getUnitOfMeasurement(),
                product.getUnitCost(),
                product.getMinStockLevel(),
                product.getManufacturer() != null ? product.getManufacturer().getId() : null,
                product.getManufacturer() != null ? product.getManufacturer().getName() : null,
                product.getCreatedAt(),
                quantity,
                StockStatus.of(quantity, product.getMinStockLevel()),
                product.getUnitCost() != null ? quantity.multiply(product.getUnitCost()) : BigDecimal.ZERO,
                product.getPreferredSupplier() != null ? product.getPreferredSupplier().getId() : null,
                product.getPreferredSupplier() != null ? product.getPreferredSupplier().getName() : null
        );
    }
}
