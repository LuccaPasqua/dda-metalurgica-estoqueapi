package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.entity.*;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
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

    // Limite de linhas na exportação CSV do histórico.
    static final int MAX_EXPORT_ROWS = 10_000;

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

    // Entrada pelo endpoint público (POST /api/movements).
    // A movimentação vinculada a uma compra só nasce pelo recebimento da compra (PurchaseRequestService.receiveItem);
    // aceitar o vínculo aqui permitiria lançar a entrada à mão e depois receber a compra de novo (estoque em dobro).
    @Transactional
    public StockMovement register(StockMovementRequestDTO dto, User loggedUser) {
        if (dto.purchaseRequestId() != null) {
            throw new IllegalArgumentException(
                    "Para dar entrada de uma compra, use a opção \"Receber\" na tela de compras.");
        }
        return create(dto, loggedUser);
    }

    @Transactional
    public StockMovement create(StockMovementRequestDTO dto, User loggedUser) {
        // O DTO já valida @Positive na API, mas este método também é chamado internamente
        // (PurchaseRequestService.receiveItem), sem passar pelo @Valid. Por isso a checagem fica aqui.
        if (dto.quantity() == null || dto.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("A quantidade movimentada deve ser maior que zero.");
        }

        if (dto.type() != MovementType.IN && dto.type() != MovementType.OUT) {
            throw new IllegalArgumentException("Tipo de movimentação inválido: " + dto.type());
        }

        validateMotive(dto.type(), dto.motive());

        Product product = productRepository.findById(dto.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));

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

        // Regra de negócio: atualiza o saldo do produto (o lock otimista do @Version barra saídas simultâneas).
        BigDecimal currentStock = product.getCurrentQuantity() != null ? product.getCurrentQuantity() : BigDecimal.ZERO;

        if (dto.type() == MovementType.IN) {
            product.setCurrentQuantity(currentStock.add(dto.quantity()));
        } else {
            if (currentStock.compareTo(dto.quantity()) < 0) {
                throw new IllegalArgumentException(
                        "Estoque insuficiente para esta saída. Saldo atual: " + currentStock.stripTrailingZeros().toPlainString());
            }
            product.setCurrentQuantity(currentStock.subtract(dto.quantity()));
        }

        productRepository.save(product);

        // Registro histórico da movimentação, com o usuário autenticado gravado permanentemente.
        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setSupplier(supplier);
        movement.setUser(loggedUser);
        movement.setPurchaseRequest(purchaseRequest);
        movement.setType(dto.type());
        movement.setMotive(dto.motive());
        movement.setReference(dto.reference() != null && !dto.reference().isBlank() ? dto.reference().trim() : null);
        movement.setQuantity(dto.quantity());
        movement.setCreatedAt(LocalDateTime.now());

        alertService.processStockLevel(product);

        return stockMovementRepository.save(movement);
    }

    static void validateMotive(MovementType type, MotiveStockMovement motive) {
        if (motive == null) {
            throw new IllegalArgumentException("O motivo da movimentação é obrigatório.");
        }
        if (!motive.isAllowedFor(type)) {
            throw new IllegalArgumentException(
                    "O motivo \"" + motive.getLabel() + "\" não pode ser usado numa " + type.getLabel().toLowerCase() + ".");
        }
    }

    @Transactional(readOnly = true)
    public Page<StockMovement> findAllByProductId(Long productId, int page, int size) {
        size = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(Math.max(page, 0), size);
        return stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<StockMovement> search(MovementFilter filter, int page, int size) {
        size = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(Math.max(page, 0), size, Sort.by(Sort.Direction.DESC, "createdAt"));

        return stockMovementRepository.findAll(toSpecification(filter), pageable);
    }

    // Mesmos filtros do histórico, sem paginação (limitado a MAX_EXPORT_ROWS), para o CSV.
    @Transactional(readOnly = true)
    public List<StockMovement> searchForExport(MovementFilter filter) {
        Pageable pageable = PageRequest.of(0, MAX_EXPORT_ROWS, Sort.by(Sort.Direction.DESC, "createdAt"));
        return stockMovementRepository.findAll(toSpecification(filter), pageable).getContent();
    }

    private Specification<StockMovement> toSpecification(MovementFilter filter) {
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new IllegalArgumentException("A data inicial não pode ser depois da data final.");
        }

        LocalDateTime start = filter.from() != null ? filter.from().atStartOfDay() : null;
        LocalDateTime end = filter.to() != null ? filter.to().plusDays(1).atStartOfDay() : null;

        return Specification
                .where(StockMovementSpecs.hasProduct(filter.productId()))
                .and(StockMovementSpecs.hasType(filter.type()))
                .and(StockMovementSpecs.hasMotive(filter.motive()))
                .and(StockMovementSpecs.hasUser(filter.userId()))
                .and(StockMovementSpecs.productMatches(filter.q()))
                .and(StockMovementSpecs.createdFrom(start))
                .and(StockMovementSpecs.createdBefore(end));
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

    public record MovementFilter(
            Long productId,
            MovementType type,
            MotiveStockMovement motive,
            Long userId,
            String q,
            LocalDate from,
            LocalDate to
    ) {
    }
}
