package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.enums.TypeStockMovement;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StockMovementResponseDTO(
        Long id,
        String productName,
        String userName,
        String supplierName,
        TypeStockMovement type,
        String motive,
        BigDecimal quantity,
        LocalDateTime createdAt
) {

}
