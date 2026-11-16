package br.org.sesisenai.estoqueapi.dto;

import java.math.BigDecimal;

// Consumo de uma pastilha no período, separado por motivo.
public record ConsumptionItemDTO(
        Long productId,
        String code,
        String name,
        String unitOfMeasurement,
        BigDecimal productionConsumption,
        BigDecimal loss,
        BigDecimal adjustmentOut,
        BigDecimal totalOut,
        BigDecimal totalIn,
        BigDecimal unitCost,
        BigDecimal totalOutCost
) {
}
