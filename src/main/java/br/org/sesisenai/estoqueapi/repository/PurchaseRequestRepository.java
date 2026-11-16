package br.org.sesisenai.estoqueapi.repository;

import br.org.sesisenai.estoqueapi.entity.PurchaseRequest;
import br.org.sesisenai.estoqueapi.enums.StatusPurchaseRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

@Repository
public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, Long> {

    List<PurchaseRequest> findAllByOrderByCreatedAtDesc();

    List<PurchaseRequest> findByProductIdOrderByCreatedAtDesc(Long productId);

    List<PurchaseRequest> findByCreatedBy_IdOrderByCreatedAtDesc(Long userId);

    List<PurchaseRequest> findByStatusOrderByCreatedAtDesc(StatusPurchaseRequest status);

    List<PurchaseRequest> findByQuantityGreaterThan(BigDecimal value);

    boolean existsByProductIdAndStatus(Long productId, StatusPurchaseRequest status);

    boolean existsBySupplierId(Long supplierId);

    boolean existsByProductId(Long id);

    // Quantidade já encomendada (pendente ou aprovada) por produto: entra no cálculo da reposição
    // para não sugerir comprar de novo o que já está a caminho.
    @Query("""
    SELECT pr.product.id AS productId, SUM(pr.quantity) AS total
    FROM PurchaseRequest pr
    WHERE pr.status IN :statuses
    GROUP BY pr.product.id
    """)
    List<ProductQuantity> sumQuantityByProductAndStatusIn(@Param("statuses") Collection<StatusPurchaseRequest> statuses);

    interface ProductQuantity {
        Long getProductId();
        BigDecimal getTotal();
    }
}
