package br.org.sesisenai.estoqueapi.repository;

import br.org.sesisenai.estoqueapi.entity.Product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>,  JpaSpecificationExecutor<Product> {

    Optional<Product> findByCode(String code);

    List<Product> findAllByManufacturerId(Long manufacturerId);

    boolean existsByCode(String code);

    // Busca produtos cujo nome contenha o termo digitado, ignorando maiúsculas e minúsculas
    // Exemplo: buscar "parafuso" encontra "Parafuso Sextavado M8"
    List<Product> findByNameContainingIgnoreCase(String name);

    // Retorna true se houver qualquer produto associado a este fabricante
    boolean existsByManufacturerId(Long manufacturerId);

    // Verifica se existe outro produto com o mesmo código, exceto o produto atual que está sendo editado
    boolean existsByCodeAndIdNot(String code, Long id);

    long countByPreferredSupplierId(Long supplierId);

  //  @Query("""
  //   SELECT p FROM Product p
  //   WHERE LOWER(p.code) LIKE LOWER(CONCAT('%', :term, '%'))
  //      OR LOWER(p.name) LIKE LOWER(CONCAT('%', :term, '%'))
  //      OR LOWER(p.description) LIKE LOWER(CONCAT('%', :term, '%'))
  //   ORDER BY p.name
  //   """)
    // List<Product> search(@Param("term") String term);

    // Produtos monitorados (mínimo > 0) com saldo até o limiar de atenção (mínimo × fator).
    // A separação entre crítico e atenção é feita por StockStatus, para a regra ficar num lugar só.
    @Query("""
    SELECT p FROM Product p
    WHERE p.minStockLevel > 0
      AND p.currentQuantity <= p.minStockLevel * :factor
    """)
    List<Product> findAtOrBelowAttentionLevel(@Param("factor") BigDecimal factor);

    @Query("SELECT COALESCE(SUM(p.currentQuantity), 0) FROM Product p")
    BigDecimal sumCurrentQuantity();

    @Query("SELECT COALESCE(SUM(p.currentQuantity * p.unitCost), 0) FROM Product p")
    BigDecimal sumStockValue();
}
