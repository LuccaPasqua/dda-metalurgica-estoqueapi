package br.org.sesisenai.estoqueapi.repository;

import java.math.BigDecimal;

import org.springframework.data.jpa.domain.Specification;
import br.org.sesisenai.estoqueapi.entity.Product;

// Filtros opcionais da busca de produtos. Filtro nulo/vazio devolve null, e o Specification ignora.
// Os atributos são simples (String, BigDecimal), então são lidos direto com root.get("campo").
public class ProductSpecs {

   private ProductSpecs() {
   }

   // Busca livre (?q=): código, nome ou descrição contendo o termo, sem diferenciar maiúsculas.
   public static Specification<Product> matchesTerm(String term){
      return (root, query, cb) -> {
         if (isBlank(term)) return null;
         String like = "%" + term.trim().toLowerCase() + "%";
         return cb.or(
               cb.like(cb.lower(root.get("code")), like),
               cb.like(cb.lower(root.get("name")), like),
               cb.like(cb.lower(root.get("description")), like));
      };
   }

   public static Specification<Product> hasId(Long id){
      return (root, query, cb) ->
         id == null ? null : cb.equal(root.get("id"), id);
   }

   public static Specification<Product> nameContains(String name){
      return (root, query, cb) ->
         isBlank(name) ? null : cb.like(cb.lower(root.get("name")), "%" + name.trim().toLowerCase() + "%");
   }

   public static Specification<Product> descriptionContains(String description){
      return (root, query, cb) ->
         isBlank(description) ? null : cb.like(cb.lower(root.get("description")), "%" + description.trim().toLowerCase() + "%");
   }

   public static Specification<Product> hasCode(String code){
      return (root, query, cb) ->
         isBlank(code) ? null : cb.equal(cb.lower(root.get("code")), code.trim().toLowerCase());
   }

   public static Specification<Product> hasUnitOfMeasurement(String unitOfMeasurement){
      return (root, query, cb) ->
         isBlank(unitOfMeasurement) ? null : cb.equal(cb.lower(root.get("unitOfMeasurement")), unitOfMeasurement.trim().toLowerCase());
   }

   public static Specification<Product> hasUnitCost(BigDecimal unitCost){
      return (root, query, cb) ->
         unitCost == null ? null : cb.equal(root.get("unitCost"), unitCost);
   }

   public static Specification<Product> hasMinStockLevel(BigDecimal minStockLevel){
      return (root, query, cb) ->
         minStockLevel == null ? null : cb.equal(root.get("minStockLevel"), minStockLevel);
   }

   private static boolean isBlank(String value) {
      return value == null || value.isBlank();
   }
}
