package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.ConsumptionItemDTO;
import br.org.sesisenai.estoqueapi.dto.ConsumptionReportDTO;
import br.org.sesisenai.estoqueapi.dto.ReplenishmentItemDTO;
import br.org.sesisenai.estoqueapi.dto.ReplenishmentItemDTO.SupplierSource;
import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.entity.Supplier;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.enums.StatusPurchaseRequest;
import br.org.sesisenai.estoqueapi.enums.StockStatus;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.PurchaseRequestRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository.MovementTotal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReportService {

    // Estoque-alvo da reposição: o dobro do mínimo. A sugestão de compra leva o saldo até esse alvo,
    // descontando o que já foi pedido e ainda não chegou.
    static final BigDecimal TARGET_MULTIPLIER = new BigDecimal("2");
    private static final int DEFAULT_PERIOD_DAYS = 30;
    private static final int MAX_PERIOD_DAYS = 366;

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final PurchaseRequestRepository purchaseRequestRepository;

    public ReportService(
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            PurchaseRequestRepository purchaseRequestRepository
    ) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.purchaseRequestRepository = purchaseRequestRepository;
    }

    // Itens críticos e em atenção, do mais grave para o menos grave, com a quantidade sugerida de compra.
    @Transactional(readOnly = true)
    public List<ReplenishmentItemDTO> replenishment() {
        Map<Long, BigDecimal> openPurchases = purchaseRequestRepository
                .sumQuantityByProductAndStatusIn(List.of(StatusPurchaseRequest.PENDING, StatusPurchaseRequest.APPROVED))
                .stream()
                .collect(Collectors.toMap(
                        PurchaseRequestRepository.ProductQuantity::getProductId,
                        PurchaseRequestRepository.ProductQuantity::getTotal
                ));

        return productRepository.findAtOrBelowAttentionLevel(StockStatus.ATTENTION_FACTOR).stream()
                .map(product -> toReplenishmentItem(product, openPurchases.getOrDefault(product.getId(), BigDecimal.ZERO)))
                .filter(item -> item.status() != StockStatus.OK)
                .sorted(Comparator
                        .comparing(ReplenishmentItemDTO::status)
                        .thenComparing(item -> coverage(item.currentQuantity(), item.minStockLevel()))
                        .thenComparing(ReplenishmentItemDTO::code))
                .toList();
    }

    @Transactional(readOnly = true)
    public ConsumptionReportDTO consumption(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_PERIOD_DAYS - 1L);

        if (start.isAfter(end)) {
            throw new IllegalArgumentException("A data inicial não pode ser depois da data final.");
        }
        if (start.plusDays(MAX_PERIOD_DAYS).isBefore(end)) {
            throw new IllegalArgumentException("O período do relatório pode ter no máximo " + MAX_PERIOD_DAYS + " dias.");
        }

        List<MovementTotal> totals = stockMovementRepository.sumQuantityByProductTypeAndMotive(
                start.atStartOfDay(),
                end.plusDays(1).atStartOfDay()
        );

        Map<Long, Accumulator> byProduct = new HashMap<>();
        for (MovementTotal total : totals) {
            byProduct.computeIfAbsent(total.getProductId(), id -> new Accumulator()).add(total);
        }

        Map<Long, Product> products = productRepository.findAllById(byProduct.keySet()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<ConsumptionItemDTO> items = byProduct.entrySet().stream()
                .filter(entry -> products.containsKey(entry.getKey()))
                .map(entry -> entry.getValue().toItem(products.get(entry.getKey())))
                .sorted(Comparator.comparing(ConsumptionItemDTO::totalOut).reversed()
                        .thenComparing(ConsumptionItemDTO::code))
                .toList();

        return new ConsumptionReportDTO(
                start,
                end,
                sum(items, ConsumptionItemDTO::productionConsumption),
                sum(items, ConsumptionItemDTO::loss),
                sum(items, ConsumptionItemDTO::totalOut),
                sum(items, ConsumptionItemDTO::totalIn),
                sum(items, ConsumptionItemDTO::totalOutCost),
                items
        );
    }

    ReplenishmentItemDTO toReplenishmentItem(Product product, BigDecimal openPurchaseQuantity) {
        BigDecimal current = product.getCurrentQuantity() != null ? product.getCurrentQuantity() : BigDecimal.ZERO;
        BigDecimal min = product.getMinStockLevel();
        BigDecimal target = min.multiply(TARGET_MULTIPLIER);
        BigDecimal suggested = suggestedQuantity(current, min, openPurchaseQuantity);
        BigDecimal unitCost = product.getUnitCost() != null ? product.getUnitCost() : BigDecimal.ZERO;

        Optional<Supplier> preferred = Optional.ofNullable(product.getPreferredSupplier());
        Optional<Supplier> supplier = preferred.or(() -> stockMovementRepository
                .findFirstByProductIdAndTypeAndSupplierIsNotNullOrderByCreatedAtDesc(product.getId(), MovementType.IN)
                .map(movement -> movement.getSupplier()));
        SupplierSource source = preferred.isPresent()
                ? SupplierSource.PREFERRED
                : supplier.map(s -> SupplierSource.LAST_PURCHASE).orElse(null);

        return new ReplenishmentItemDTO(
                product.getId(),
                product.getCode(),
                product.getName(),
                product.getUnitOfMeasurement(),
                current,
                min,
                StockStatus.of(current, min),
                target,
                openPurchaseQuantity,
                suggested,
                unitCost,
                suggested.multiply(unitCost),
                supplier.map(Supplier::getId).orElse(null),
                supplier.map(Supplier::getName).orElse(null),
                supplier.map(Supplier::getContact).orElse(null),
                source
        );
    }

    // Regra da sugestão: máx(0, 2 × mínimo − saldo − já encomendado), arredondada para cima
    // (não se compra meia pastilha).
    static BigDecimal suggestedQuantity(BigDecimal current, BigDecimal min, BigDecimal openPurchaseQuantity) {
        BigDecimal suggested = min.multiply(TARGET_MULTIPLIER)
                .subtract(current)
                .subtract(openPurchaseQuantity != null ? openPurchaseQuantity : BigDecimal.ZERO);
        return suggested.signum() > 0 ? suggested.setScale(0, RoundingMode.CEILING) : BigDecimal.ZERO;
    }

    private static BigDecimal coverage(BigDecimal current, BigDecimal min) {
        return current.divide(min, 4, RoundingMode.HALF_UP);
    }

    private static BigDecimal sum(List<ConsumptionItemDTO> items, Function<ConsumptionItemDTO, BigDecimal> getter) {
        return items.stream().map(getter).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static final class Accumulator {
        private BigDecimal production = BigDecimal.ZERO;
        private BigDecimal loss = BigDecimal.ZERO;
        private BigDecimal adjustmentOut = BigDecimal.ZERO;
        private BigDecimal totalIn = BigDecimal.ZERO;

        void add(MovementTotal total) {
            BigDecimal quantity = total.getTotal() != null ? total.getTotal() : BigDecimal.ZERO;

            if (total.getType() == MovementType.IN) {
                totalIn = totalIn.add(quantity);
                return;
            }
            if (total.getMotive() == MotiveStockMovement.PRODUCTION_CONSUMPTION) {
                production = production.add(quantity);
            } else if (total.getMotive() == MotiveStockMovement.LOSS) {
                loss = loss.add(quantity);
            } else {
                adjustmentOut = adjustmentOut.add(quantity);
            }
        }

        ConsumptionItemDTO toItem(Product product) {
            BigDecimal totalOut = production.add(loss).add(adjustmentOut);
            BigDecimal unitCost = product.getUnitCost() != null ? product.getUnitCost() : BigDecimal.ZERO;

            return new ConsumptionItemDTO(
                    product.getId(),
                    product.getCode(),
                    product.getName(),
                    product.getUnitOfMeasurement(),
                    production,
                    loss,
                    adjustmentOut,
                    totalOut,
                    totalIn,
                    unitCost,
                    totalOut.multiply(unitCost)
            );
        }
    }
}
