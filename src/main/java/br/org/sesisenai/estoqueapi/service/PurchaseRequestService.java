package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.PurchaseRequestRequestDTO;
import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.entity.*;
import br.org.sesisenai.estoqueapi.enums.StatusPurchaseRequest;
import br.org.sesisenai.estoqueapi.enums.TypeStockMovement;
import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.PurchaseRequestRepository;
import br.org.sesisenai.estoqueapi.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PurchaseRequestService {

    private final PurchaseRequestRepository purchaseRequestRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final StockMovementService stockMovementService;

    public PurchaseRequestService(PurchaseRequestRepository purchaseRequestRepository, ProductRepository productRepository, SupplierRepository supplierRepository, StockMovementService stockMovementService, Long productId, Long supplierId, BigDecimal quantity) {
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.stockMovementService = stockMovementService;
    }

    // Retorna todas as solicitações (útil para relatórios e listagem geral)
    public List<PurchaseRequest> findAll() {
        return purchaseRequestRepository.findAll();
    }

    // Retorna uma solicitação específica pelo ID
    public PurchaseRequest findById(Long id) {
        return purchaseRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitação não encontrada."));
    }

    @Transactional
    public PurchaseRequest create(PurchaseRequestRequestDTO dto, User loggedUser){
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(()-> new ResourceNotFoundException("Produto não encontrado."));

        Supplier suppplier = supplierRepository.findById(dto.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier não encontrado!"));

        PurchaseRequest request = new PurchaseRequest();

        request.setProduct(product);
        request.setSupplier(suppplier);
        request.setCreatedAt(LocalDateTime.now());
        request.setCreatedBy(loggedUser);
        request.setQuantity(dto.quantity());
        request.setStatus(StatusPurchaseRequest.PENDING);

        return purchaseRequestRepository.save(request);
    }

    @Transactional
    public PurchaseRequest approve(Long id) {
        PurchaseRequest request = purchaseRequestRepository.findById(id)
                .orElseThrow(() ->  new ResourceNotFoundException("Purchase request não encontrada"));

        if(request.getStatus() != StatusPurchaseRequest.PENDING){
            throw new IllegalArgumentException("Apenas solicitações pendentes podem ser aprovadas.");
        }

        request.setStatus(StatusPurchaseRequest.APPROVED);
        return purchaseRequestRepository.save(request);
    }

    @Transactional
    public PurchaseRequest receiveItem(Long id, User loggedUser){
        PurchaseRequest request = purchaseRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Não existe requisição de compra com o ID: "+ id));

        if(request.getStatus() != StatusPurchaseRequest.APPROVED){
            throw new IllegalArgumentException("Apenas requisições de compras aprovadas podem ser entregues!");
        }

        request.setStatus(StatusPurchaseRequest.RECEIVED);
        purchaseRequestRepository.save(request);

        StockMovementRequestDTO movementDTO = new StockMovementRequestDTO(
                request.getProduct().getId(),
                request.getSupplier().getId(),
                request.getId(),
                TypeStockMovement.INPUT,
                "Recebimento do Pedido de Compra #"+request.getId(),
                "COMPRA-"+request.getId(),
                request.getQuantity()
        );

        stockMovementService.create(movementDTO, loggedUser);

        return request;

    }
}








