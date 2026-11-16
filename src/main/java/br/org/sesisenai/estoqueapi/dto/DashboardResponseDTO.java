package br.org.sesisenai.estoqueapi.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponseDTO(
        long totalProducts,
        BigDecimal totalUnits,
        BigDecimal totalStockValue,
        long criticalCount,
        long attentionCount,
        long movementsToday,
        long movementsLast30Days,
        List<StockMovementResponseDTO> recentMovements,
        List<ReplenishmentItemDTO> lowStockItems
) {
}
