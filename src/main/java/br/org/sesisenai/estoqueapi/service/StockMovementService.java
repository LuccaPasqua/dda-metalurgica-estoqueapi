package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.entity.*;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.PurchaseRequestRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementRepository;
import br.org.sesisenai.estoqueapi.repository.StockMovementSpecs;
import br.org.sesisenai.estoqueapi.repository.SupplierRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class StockMovementService {

    private final StockMovementRepository stockMovementRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final AlertService alertService;
    private final PurchaseRequestRepository purchaseRequestRepository;

    public StockMovementService(
        StockMovementRepository stockMovementRepository, 
        ProductRepository productRepository,
        SupplierRepository supplierRepository,
        AlertService alertService,
        PurchaseRequestRepository purchaseRequestRepository
    ) {
        this.stockMovementRepository = stockMovementRepository;
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.alertService = alertService;
        this.purchaseRequestRepository = purchaseRequestRepository;
    }

    @Transactional
    public StockMovement create(StockMovementRequestDTO dto, User loggedUser) {
       

        // 1. Validação de quantidade (Garantir que a quantidade da requisição seja
        // maior que ZERO)
        // O DTO já valida @Positive na API, mas este método também é chamado internamente
        // (PurchaseRequestService.receiveItem), sem passar pelo @Valid. Por isso a checagem fica aqui.
        if (dto.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("A quantidade movimentada deve ser maior que zero.");
        }

        // Validação de tipo
        if(dto.type() != MovementType.IN && dto.type() != MovementType.OUT){
            throw new IllegalArgumentException("Tipo de transação inválida. Transação deve ser INPUT ou OUTPUT e não: " + dto.type());
        }


         // 2. Busca o Produto
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));

        // 3. Busca o Fornecedor (se foi enviado no DTO)
        Supplier supplier = null;
        if (dto.supplierId() != null) {
            supplier = supplierRepository.findById(dto.supplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Fornecedor não encontrado."));
        }

        PurchaseRequest purchaseRequest = null;
        if(dto.purchaseRequestId() != null){
            purchaseRequest = purchaseRequestRepository.findById(dto.purchaseRequestId())
                    .orElseThrow(() -> new ResourceNotFoundException("Requisição de compra não encontrada."));

            if(!purchaseRequest.getProduct().getId().equals(product.getId())){
                throw new IllegalArgumentException("A requisição de compra informada pertence a outro produto.");
            }
        }

        // 4. Regra de Negócio: Atualiza o saldo do produto
        // Se currentQuantity for null, inicializamos com ZERO para evitar
        // NullPointerException
        BigDecimal currentStock = product.getCurrentQuantity() != null ? product.getCurrentQuantity() : BigDecimal.ZERO;

        if (dto.type() == MovementType.IN) {
            product.setCurrentQuantity(currentStock.add(dto.quantity()));
        } else if (dto.type() == MovementType.OUT) {
            if (currentStock.compareTo(dto.quantity()) < 0) {
                throw new IllegalArgumentException(
                        "Estoque insuficiente para esta saída. Saldo atual: " + currentStock);
            }
            product.setCurrentQuantity(currentStock.subtract(dto.quantity()));
        }

        // 5. Salva a nova quantidade do Produto
        productRepository.save(product);

        // 6. Monta e salva o registro histórico da Movimentação
        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setSupplier(supplier);
        movement.setUser(loggedUser); // <-- O usuário autenticado fica registrado permanentemente
        movement.setPurchaseRequest(purchaseRequest);
        movement.setType(dto.type());
        movement.setMotive(dto.motive());
        movement.setReference(dto.reference());
        movement.setQuantity(dto.quantity());
        movement.setCreatedAt(LocalDateTime.now());


        alertService.processStockLevel(product);

        return stockMovementRepository.save(movement);
    }

    @Transactional(readOnly = true)
    public Page<StockMovement> findAllByProductId(Long productId, int page, int size) {
        size = Math.min(size, 100);
        Pageable pageable = PageRequest.of(page, size);

        return stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productId, pageable); 
    }

    @Transactional(readOnly = true)
    public Page<StockMovement> search(
        Long productId, MovementType type, Long userId, LocalDate from, LocalDate to, int page, int size
    ) {

        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("A data inicial não pode ser depois da data final.");
        }

        LocalDateTime start = from != null ? from.atStartOfDay() : null;
        LocalDateTime end = to != null ? to.plusDays(1).atStartOfDay() : null;

        size = Math.min(size, 100);
        Pageable pageable = PageRequest.of(page,size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<StockMovement> spec = Specification
                .where(StockMovementSpecs.hasProduct(productId))
                .and(StockMovementSpecs.hasType(type))
                .and(StockMovementSpecs.hasUser(userId))
                .and(StockMovementSpecs.createdFrom(start))
                .and(StockMovementSpecs.createdBefore(end));

        return stockMovementRepository.findAll(spec,pageable);
    }

    @Transactional(readOnly = true)
    public List<StockAuditDTO> auditStock(){
        return productRepository.findAll().stream().map(product -> {
                BigDecimal in = stockMovementRepository.sumQuantityByProductIdAndType(product.getId(), MovementType.IN);
            
                BigDecimal out = stockMovementRepository.sumQuantityByProductIdAndType(product.getId(), MovementType.OUT);

                BigDecimal calculated = in.subtract(out);
                BigDecimal stored = product.getCurrentQuantity() != null ? product.getCurrentQuantity() : BigDecimal.ZERO;

                return new StockAuditDTO(
                    product.getId(),
                    product.getName(), 
                    stored, 
                    calculated, 
                    stored.compareTo(calculated) == 0
                );
            })
            .toList();
    }
}
