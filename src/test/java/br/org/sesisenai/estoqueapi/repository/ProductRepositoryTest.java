package br.org.sesisenai.estoqueapi.repository;

import br.org.sesisenai.estoqueapi.config.JpaAuditingConfig;
import br.org.sesisenai.estoqueapi.entity.Manufacturer;
import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.enums.StockStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class ProductRepositoryTest {

    @Autowired private ProductRepository productRepository;
    @Autowired private ManufacturerRepository manufacturerRepository;

    private Manufacturer manufacturer;

    @BeforeEach
    void setUp() {
        manufacturer = new Manufacturer();
        manufacturer.setName("Sandvik Coromant");
        manufacturer = manufacturerRepository.save(manufacturer);
    }

    // A consulta do painel/reposição precisa trazer exatamente os itens que o StockStatus
    // classifica como crítico ou atenção (a regra não pode divergir entre banco e Java).
    @Test
    void consultaDeLimiarBateComAClassificacaoDoStockStatus() {
        List<Product> products = List.of(
                product("A", "5", "10"),     // crítico
                product("B", "10", "10"),    // crítico (no mínimo)
                product("C", "0", "10"),     // crítico (zerado)
                product("D", "12", "10"),    // atenção (20% acima)
                product("E", "12.01", "10"), // ok
                product("F", "30", "10"),    // ok
                product("G", "0", "0")       // sem mínimo: não monitorado
        );

        Set<String> found = productRepository.findAtOrBelowAttentionLevel(StockStatus.ATTENTION_FACTOR).stream()
                .map(Product::getCode)
                .collect(Collectors.toSet());

        Set<String> expected = products.stream()
                .filter(p -> StockStatus.of(p.getCurrentQuantity(), p.getMinStockLevel()) != StockStatus.OK)
                .map(Product::getCode)
                .collect(Collectors.toSet());

        assertThat(found).isEqualTo(expected).containsExactlyInAnyOrder("A", "B", "C", "D");
    }

    @Test
    void somasDoPainelUsamSaldoECusto() {
        product("A", "10", "5");  // 10 × 2,50 = 25
        product("B", "4", "5");   //  4 × 2,50 = 10

        assertThat(productRepository.sumCurrentQuantity()).isEqualByComparingTo("14");
        assertThat(productRepository.sumStockValue()).isEqualByComparingTo("35");
    }

    private Product product(String code, String quantity, String minimum) {
        Product product = new Product();
        product.setCode(code);
        product.setName("Pastilha " + code);
        product.setUnitOfMeasurement("UN");
        product.setUnitCost(new BigDecimal("2.50"));
        product.setMinStockLevel(new BigDecimal(minimum));
        product.setCurrentQuantity(new BigDecimal(quantity));
        product.setManufacturer(manufacturer);
        return productRepository.save(product);
    }
}
