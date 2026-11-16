package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.DashboardResponseDTO;
import br.org.sesisenai.estoqueapi.dto.ReplenishmentItemDTO;
import br.org.sesisenai.estoqueapi.dto.StockMovementResponseDTO;
import br.org.sesisenai.estoqueapi.enums.StockStatus;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

// Indicadores da tela inicial calculados no banco (COUNT/SUM), sem carregar o estoque inteiro.
@Service
public class DashboardService {

    private static final int LOW_STOCK_ITEMS_LIMIT = 10;

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ReportService reportService;

    public DashboardService(
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            ReportService reportService
    ) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.reportService = reportService;
    }

    @Transactional(readOnly = true)
    public DashboardResponseDTO summary() {
        List<ReplenishmentItemDTO> lowStock = reportService.replenishment();
        long critical = lowStock.stream().filter(item -> item.status() == StockStatus.CRITICAL).count();
        long attention = lowStock.size() - critical;

        LocalDate today = LocalDate.now();

        return new DashboardResponseDTO(
                productRepository.count(),
                productRepository.sumCurrentQuantity(),
                productRepository.sumStockValue(),
                critical,
                attention,
                stockMovementRepository.countByCreatedAtGreaterThanEqual(today.atStartOfDay()),
                stockMovementRepository.countByCreatedAtGreaterThanEqual(today.minusDays(29).atStartOfDay()),
                stockMovementRepository.findTop8ByOrderByCreatedAtDesc().stream()
                        .map(StockMovementResponseDTO::from)
                        .toList(),
                lowStock.stream().limit(LOW_STOCK_ITEMS_LIMIT).toList()
        );
    }
}
