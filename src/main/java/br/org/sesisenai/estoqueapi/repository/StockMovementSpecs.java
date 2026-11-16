package br.org.sesisenai.estoqueapi.repository;

import java.time.LocalDateTime;

import org.springframework.data.jpa.domain.Specification;

import br.org.sesisenai.estoqueapi.entity.StockMovement;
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

    public static Specification<StockMovement> createdFrom(LocalDateTime start) {
        return (root, query, cb) ->
            start == null ? null : cb.greaterThanOrEqualTo(root.get("createdAt"), start);
    }

    public static Specification<StockMovement> createdBefore(LocalDateTime end) {
        return (root, query, cb) ->
            end == null ? null : cb.lessThan(root.get("createdAt"), end);
    }
}