package br.org.sesisenai.estoqueapi.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ConsumptionReportDTO(
        LocalDate from,
        LocalDate to,
        BigDecimal totalProductionConsumption,
        BigDecimal totalLoss,
        BigDecimal totalOut,
        BigDecimal totalIn,
        BigDecimal totalOutCost,
        List<ConsumptionItemDTO> items
) {
}
