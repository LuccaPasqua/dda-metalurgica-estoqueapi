package br.org.sesisenai.estoqueapi;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.entity.Product;
import br.org.sesisenai.estoqueapi.entity.StockMovement;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.PurchaseRequestRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import br.org.sesisenai.estoqueapi.repository.SupplierRepository;
import br.org.sesisenai.estoqueapi.service.AlertService;
import br.org.sesisenai.estoqueapi.service.StockMovementService;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
public class StockMovementServiceTest {

   @Mock private StockMovementRepository stockMovementRepository;
   @Mock private ProductRepository productRepository;
   @Mock private SupplierRepository supplierRepository;
   @Mock private AlertService alertService;
   @Mock private PurchaseRequestRepository purchaseRequestRepository;

   
   @InjectMocks private StockMovementService service;

   @Test 
   void entradaSomaAoSaldo(){
      Product product = new Product();
      product.setId(1L);
      product.setCurrentQuantity(new BigDecimal("10"));
      product.setMinStockLevel(new BigDecimal("5"));

      User user = new User();
      user.setId(7L);

      StockMovementRequestDTO dto = new StockMovementRequestDTO(
         1L, null, null, MovementType.IN, MotiveStockMovement.PURCHASE, "NF-123", new BigDecimal("5"));

      when(productRepository.findById(1L)).thenReturn(Optional.of(product));
      when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(inv -> inv.getArgument(0));

      StockMovement result = service.create(dto, user);

      assertThat(product.getCurrentQuantity()).isEqualByComparingTo("15");
      assertThat(result.getType()).isEqualTo(MovementType.IN);
      verify(alertService).processStockLevel(product);
   }

   @Test 
   void saidaMaiorQueSaldoELancaErroENaoAlteraSaldo() {
      Product product = new Product();
      product.setId(1L);
      product.setCurrentQuantity(new BigDecimal("3"));

      StockMovementRequestDTO dto = new StockMovementRequestDTO(1L, null, null, MovementType.OUT, MotiveStockMovement.PRODUCTION_CONSUMPTION, null, new BigDecimal("8"));

      when(productRepository.findById(1L)).thenReturn(Optional.of(product));

      assertThrows(br.org.sesisenai.estoqueapi.exception.BusinessRuleException.class, () -> service.create(dto, new User()));

      assertThat(product.getCurrentQuantity()).isEqualByComparingTo("3");
      verify(stockMovementRepository, never()).save(any());
      verify(alertService, never()).processStockLevel(any());
   }

   @Test
   void motivoQueNaoCombinaComOTipoELancaErro() {
      StockMovementRequestDTO dto = new StockMovementRequestDTO(
         1L, null, null, MovementType.OUT, MotiveStockMovement.PURCHASE, null, new BigDecimal("1"));

      assertThrows(IllegalArgumentException.class, () -> service.create(dto, new User()));

      verifyNoInteractions(productRepository, stockMovementRepository, alertService);
   }

   @Test
   void lancamentoManualNaoAceitaVinculoComCompra() {
      // Evita entrada em dobro: a entrada de uma compra só nasce pelo "receber" da requisição.
      StockMovementRequestDTO dto = new StockMovementRequestDTO(
         1L, 2L, 99L, MovementType.IN, MotiveStockMovement.PURCHASE, "NF-1", new BigDecimal("5"));

      assertThrows(IllegalArgumentException.class, () -> service.register(dto, new User()));

      verifyNoInteractions(productRepository, stockMovementRepository, purchaseRequestRepository, alertService);
   }
}
