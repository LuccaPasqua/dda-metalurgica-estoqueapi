package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.entity.*;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.enums.TypeStockMovement;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import br.org.sesisenai.estoqueapi.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class StockMovementService {

    private final StockMovementRepository stockMovementRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final AlertService alertService;

    public StockMovementService(StockMovementRepository stockMovementRepository, ProductRepository productRepository, SupplierRepository supplierRepository, AlertService alertService) {
        this.stockMovementRepository = stockMovementRepository;
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.alertService = alertService;
    }

    @Transactional
    public StockMovement create(StockMovementRequestDTO dto, User loggedUser) {
        // 1. Busca o Produto
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));

        // 2. Busca o Fornecedor (se foi enviado no DTO)
        Supplier supplier = null;
        if (dto.supplierId() != null) {
            supplier = supplierRepository.findById(dto.supplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Fornecedor não encontrado."));
        }

        // 3. Validação de quantidade (Garantir que a quantidade da requisição seja maior que ZERO)
        if (dto.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("A quantidade movimentada deve ser maior que zero.");
        }

        // 4. Regra de Negócio: Atualiza o saldo do produto
        // Se currentQuantity for null, inicializamos com ZERO para evitar NullPointerException
        BigDecimal currentStock = product.getCurrentQuantity() != null ? product.getCurrentQuantity() : BigDecimal.ZERO;

        if (dto.type() == TypeStockMovement.INPUT) {
            product.setCurrentQuantity(currentStock.add(dto.quantity()));
        } else if (dto.type() == TypeStockMovement.OUTPUT) {
            if (currentStock.compareTo(dto.quantity()) < 0) {
                throw new IllegalArgumentException("Estoque insuficiente para esta saída. Saldo atual: " + currentStock);
            }
            product.setCurrentQuantity(currentStock.subtract(dto.quantity()));
        }

        // TODO: Aqui no futuro você pode colocar um IF verificando se a nova quantidade
        // ficou menor que o product.getMinStockLevel() para gerar um ALERT.

        // 5. Salva a nova quantidade do Produto
        productRepository.save(product);

        // 6. Monta e salva o registro histórico da Movimentação
        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setSupplier(supplier);
        movement.setUser(loggedUser); // <-- O usuário autenticado fica registrado permanentemente
        movement.setType(dto.type());
        movement.setMotive(dto.motive());
        movement.setReference(dto.reference());
        movement.setQuantity(dto.quantity());
        movement.setCreatedAt(LocalDateTime.now());

        // Relacionamento com PurchaseRequest omitido por enquanto para simplicidade

        alertService.processStockLevel(product);

        return stockMovementRepository.save(movement);
    }

    @Transactional(readOnly = true)
    public List<StockMovement> findAllByProductId(Long productId) {
        return stockMovementRepository.findByProductId(productId); // Supondo que você criou este método no repository
    }
}
