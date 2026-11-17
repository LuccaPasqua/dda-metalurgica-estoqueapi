package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.ReplenishmentItemDTO;
import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.entity.StockMovement;
import br.org.sesisenai.estoqueapi.entity.Supplier;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.enums.StockStatus;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.PurchaseRequestRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private StockMovementRepository stockMovementRepository;
    @Mock private PurchaseRequestRepository purchaseRequestRepository;

    @InjectMocks private ReportService reportService;

    @Test
    void sugestaoLevaOSaldoAteODobroDoMinimo() {
        assertThat(ReportService.suggestedQuantity(bd("5"), bd("20"), BigDecimal.ZERO)).isEqualByComparingTo("35");
    }

    @Test
    void sugestaoDescontaOQueJaFoiEncomendado() {
        assertThat(ReportService.suggestedQuantity(bd("5"), bd("20"), bd("30"))).isEqualByComparingTo("5");
    }

    @Test
    void sugestaoNuncaEhNegativaEArredondaParaCima() {
        assertThat(ReportService.suggestedQuantity(bd("45"), bd("20"), BigDecimal.ZERO)).isEqualByComparingTo("0");
        assertThat(ReportService.suggestedQuantity(bd("4.5"), bd("10"), BigDecimal.ZERO)).isEqualByComparingTo("16");
    }

    @Test
    void usaOFornecedorPreferencialQuandoExiste() {
        Product product = product("3", "10");
        product.setPreferredSupplier(supplier(7L, "Distribuidora Corte Sul"));

        ReplenishmentItemDTO item = reportService.toReplenishmentItem(product, BigDecimal.ZERO);

        assertThat(item.status()).isEqualTo(StockStatus.CRITICAL);
        assertThat(item.suggestedQuantity()).isEqualByComparingTo("17");
        assertThat(item.estimatedCost()).isEqualByComparingTo("170");
        assertThat(item.supplierName()).isEqualTo("Distribuidora Corte Sul");
        assertThat(item.supplierSource()).isEqualTo(ReplenishmentItemDTO.SupplierSource.PREFERRED);
        verify(stockMovementRepository, never())
                .findFirstByProductIdAndTypeAndSupplierIsNotNullOrderByCreatedAtDesc(any(), any());
    }

    @Test
    void semPreferencialUsaOFornecedorDaUltimaEntrada() {
        Product product = product("11", "10");
        StockMovement lastPurchase = new StockMovement();
        lastPurchase.setSupplier(supplier(9L, "Metal Tec Distribuidora"));

        when(stockMovementRepository.findFirstByProductIdAndTypeAndSupplierIsNotNullOrderByCreatedAtDesc(1L, MovementType.IN))
                .thenReturn(Optional.of(lastPurchase));

        ReplenishmentItemDTO item = reportService.toReplenishmentItem(product, bd("4"));

        assertThat(item.status()).isEqualTo(StockStatus.ATTENTION);
        assertThat(item.suggestedQuantity()).isEqualByComparingTo("5");
        assertThat(item.supplierId()).isEqualTo(9L);
        assertThat(item.supplierSource()).isEqualTo(ReplenishmentItemDTO.SupplierSource.LAST_PURCHASE);
    }

    private static Product product(String quantity, String minimum) {
        Product product = new Product();
        product.setId(1L);
        product.setCode("CNMG 120408");
        product.setName("Pastilha torneamento externo");
        product.setUnitCost(bd("10"));
        product.setCurrentQuantity(bd(quantity));
        product.setMinStockLevel(bd(minimum));
        return product;
    }

    private static Supplier supplier(Long id, String name) {
        Supplier supplier = new Supplier();
        supplier.setId(id);
        supplier.setName(name);
        return supplier;
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
