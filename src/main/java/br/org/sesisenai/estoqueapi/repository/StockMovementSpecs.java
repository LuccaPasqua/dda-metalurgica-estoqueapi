package br.org.sesisenai.estoqueapi.repository;

import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import br.org.sesisenai.estoqueapi.entity.StockMovement;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;

public class StockMovementSpecs {

    public static Specification<StockMovement> hasProduct(Long productId) {
        return (root, query, cb) ->
            productId == null ? null : cb.equal(root.get("product").get("id"), productId);
    }

    public static Specification<StockMovement> hasUser(Long userId) {
        return (root, query, cb) ->
            userId == null ? null : cb.equal(root.get("user").get("id"), userId);
    }

    public static Specification<StockMovement> hasType(MovementType type) {
        return (root, query, cb) ->
            type == null ? null : cb.equal(root.get("type"), type);
    }

    public static Specification<StockMovement> hasMotive(MotiveStockMovement motive) {
        return (root, query, cb) ->
            motive == null ? null : cb.equal(root.get("motive"), motive);
    }

    // Busca livre pelo código ou nome da pastilha.
    public static Specification<StockMovement> productMatches(String term) {
        return (root, query, cb) -> {
            if (term == null || term.isBlank()) {
                return null;
            }
            String pattern = "%" + term.trim().toLowerCase(Locale.ROOT) + "%";
            return cb.or(
                cb.like(cb.lower(root.get("product").get("code")), pattern),
                cb.like(cb.lower(root.get("product").get("name")), pattern)
            );
        };
    }

    public static Specification<StockMovement> createdFrom(LocalDateTime start) {
        return (root, query, cb) ->
            start == null ? null : cb.greaterThanOrEqualTo(root.get("createdAt"), start);
    }

    public static Specification<StockMovement> createdBefore(LocalDateTime end) {
        return (root, query, cb) ->
            end == null ? null : cb.lessThan(root.get("createdAt"), end);
    }
}
