package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.exception.BusinessRuleException;

import br.org.sesisenai.estoqueapi.dto.PurchaseRequestRequestDTO;
import br.org.sesisenai.estoqueapi.dto.StockMovementRequestDTO;
import br.org.sesisenai.estoqueapi.entity.*;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;
import br.org.sesisenai.estoqueapi.enums.StatusPurchaseRequest;

import br.org.sesisenai.estoqueapi.exception.ResourceNotFoundException;
import br.org.sesisenai.estoqueapi.repository.ProductRepository;
import br.org.sesisenai.estoqueapi.repository.PurchaseRequestRepository;
import br.org.sesisenai.estoqueapi.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PurchaseRequestService {

    private final PurchaseRequestRepository purchaseRequestRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final StockMovementService stockMovementService;

    public PurchaseRequestService(PurchaseRequestRepository purchaseRequestRepository, ProductRepository productRepository, SupplierRepository supplierRepository, StockMovementService stockMovementService) {
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.stockMovementService = stockMovementService;
    }

    // Lista as solicitações (mais recentes primeiro), com filtro opcional de status.
    @Transactional(readOnly = true)
    public List<PurchaseRequest> findAll(StatusPurchaseRequest status) {
        if (status != null) {
            return purchaseRequestRepository.findByStatusOrderByCreatedAtDesc(status);
        }
        return purchaseRequestRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public PurchaseRequest findById(Long id) {
        return purchaseRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitação não encontrada."));
    }

    @Transactional
    public PurchaseRequest create(PurchaseRequestRequestDTO dto, User loggedUser){
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(()-> new ResourceNotFoundException("Produto não encontrado."));

        Supplier supplier = supplierRepository.findById(dto.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Fornecedor não encontrado."));

        PurchaseRequest request = new PurchaseRequest();
        request.setProduct(product);
        request.setSupplier(supplier);
        request.setCreatedBy(loggedUser);
        request.setQuantity(dto.quantity());
        request.setStatus(StatusPurchaseRequest.PENDING);

        return purchaseRequestRepository.save(request);
    }

    // "Gerar pedidos" a partir da sugestão de reposição: tudo ou nada.
    // Se um item falhar (produto/fornecedor inexistente), nenhuma solicitação é criada.
    @Transactional
    public List<PurchaseRequest> createBatch(List<PurchaseRequestRequestDTO> items, User loggedUser) {
        return items.stream()
                .map(item -> create(item, loggedUser))
                .toList();
    }

    @Transactional
    public PurchaseRequest approve(Long id) {
        PurchaseRequest request = purchaseRequestRepository.findById(id)
                .orElseThrow(() ->  new ResourceNotFoundException("Requisição de compra não encontrada."));

        if(request.getStatus() != StatusPurchaseRequest.PENDING){
            throw new BusinessRuleException("Apenas solicitações pendentes podem ser aprovadas.");
        }

        request.setStatus(StatusPurchaseRequest.APPROVED);
        return purchaseRequestRepository.save(request);
    }

    // Recebimento: marca como recebida e gera a entrada no estoque, vinculada à compra.
    @Transactional
    public PurchaseRequest receiveItem(Long id, User loggedUser){
        PurchaseRequest request = purchaseRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Não existe requisição de compra com o ID: "+ id));

        if(request.getStatus() != StatusPurchaseRequest.APPROVED){
            throw new BusinessRuleException("Apenas requisições de compras aprovadas podem ser recebidas!");
        }

        request.setStatus(StatusPurchaseRequest.RECEIVED);
        purchaseRequestRepository.save(request);

        StockMovementRequestDTO movementDTO = new StockMovementRequestDTO(
                request.getProduct().getId(),
                request.getSupplier().getId(),
                request.getId(),
                MovementType.IN,
                MotiveStockMovement.PURCHASE,
                "COMPRA-"+request.getId(),
                request.getQuantity()
        );

        stockMovementService.create(movementDTO, loggedUser);

        return request;
    }

    @Transactional
    public PurchaseRequest cancelPurchaseRequest(Long id){
        PurchaseRequest purchaseRequest = purchaseRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Não existe requisição de compra com o ID: "+ id));

        if(
            purchaseRequest.getStatus() != StatusPurchaseRequest.APPROVED &&
            purchaseRequest.getStatus() != StatusPurchaseRequest.PENDING
        ){
            throw new BusinessRuleException("Apenas requisições de compras aprovadas ou pendentes podem ser canceladas!");
        }

        purchaseRequest.setStatus(StatusPurchaseRequest.CANCELLED);
        purchaseRequestRepository.save(purchaseRequest);

        return purchaseRequest;
    }
}
