package br.org.sesisenai.estoqueapi.repository;

import br.org.sesisenai.estoqueapi.entity.PurchaseRequest;
import br.org.sesisenai.estoqueapi.enums.StatusPurchaseRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, Long> {

    List<PurchaseRequest> findByProductIdOrderByCreatedAtDesc(Long productId);

    List<PurchaseRequest> findByCreatedBy_IdOrderByCreatedAtDesc(Long userId);

    List<PurchaseRequest> findByStatusOrderByCreatedAtDesc(StatusPurchaseRequest status);

    List<PurchaseRequest> findByQuantityGreaterThan(BigDecimal value);

//    Optional<PurchaseRequest> findByAlertId(Long alertId);

    boolean existsByProductIdAndStatus(Long productId, StatusPurchaseRequest status);

    boolean existsBySupplierId(Long supplierId);

    boolean existsByProductId(Long id);
}
