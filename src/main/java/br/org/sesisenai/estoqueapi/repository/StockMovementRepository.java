package br.org.sesisenai.estoqueapi.repository;

import br.org.sesisenai.estoqueapi.entity.StockMovement;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long>, JpaSpecificationExecutor<StockMovement> {

    Page<StockMovement> findByProductIdOrderByCreatedAtDesc(Long productId, Pageable pageable);
    List<StockMovement> findBySupplierIdOrderByCreatedAtDesc(Long supplierId);
    List<StockMovement> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<StockMovement> findByPurchaseRequestIdOrderByCreatedAtDesc(Long purchaseRequestId);
    List<StockMovement> findByTypeOrderByCreatedAtDesc(MovementType type);
    List<StockMovement> findByMotiveOrderByCreatedAtDesc(MotiveStockMovement motive);
    List<StockMovement> findByQuantityGreaterThan(BigDecimal quantity);

    List<StockMovement> findByProductIdAndCreatedAtBetweenOrderByCreatedAtDesc(
            Long productId,
            LocalDateTime start,
            LocalDateTime end
    );

    @Query("""
    SELECT COALESCE(SUM(sm.quantity), 0) 
    FROM StockMovement sm 
    WHERE sm.product.id = :productId AND sm.type = :type
    """)
    BigDecimal sumQuantityByProductIdAndType(Long productId, MovementType type);

    List<StockMovement> findByProductId(Long productId);

    boolean existsByProductId(Long id);
    boolean existsBySupplierId(Long id);

    // Painel
    long countByCreatedAtGreaterThanEqual(LocalDateTime start);

    List<StockMovement> findTop8ByOrderByCreatedAtDesc();

    // Relatório de consumo: totais por produto, tipo e motivo dentro do período.
    @Query("""
    SELECT sm.product.id AS productId, sm.type AS type, sm.motive AS motive, SUM(sm.quantity) AS total
    FROM StockMovement sm
    WHERE sm.createdAt >= :start AND sm.createdAt < :end
    GROUP BY sm.product.id, sm.type, sm.motive
    """)
    List<MovementTotal> sumQuantityByProductTypeAndMotive(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    // Fornecedor da última entrada, usado na reposição quando o produto não tem fornecedor preferencial.
    Optional<StockMovement> findFirstByProductIdAndTypeAndSupplierIsNotNullOrderByCreatedAtDesc(Long productId, MovementType type);

    interface MovementTotal {
        Long getProductId();
        MovementType getType();
        MotiveStockMovement getMotive();
        BigDecimal getTotal();
    }
}
