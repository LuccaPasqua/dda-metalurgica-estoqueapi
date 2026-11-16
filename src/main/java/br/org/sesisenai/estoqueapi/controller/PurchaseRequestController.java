package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.PurchaseRequestRequestDTO;
import br.org.sesisenai.estoqueapi.dto.PurchaseRequestResponseDTO;
import br.org.sesisenai.estoqueapi.entity.PurchaseRequest;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.service.PurchaseRequestService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/request")
@Tag(name="Requisição de compra", description="Gerenciamento das requisições de compra.")
public class PurchaseRequestController {

    private final PurchaseRequestService purchaseRequestService;

    public PurchaseRequestController(PurchaseRequestService purchaseRequestService) {
        this.purchaseRequestService = purchaseRequestService;
    }

    @GetMapping
    public ResponseEntity<List<PurchaseRequestResponseDTO>> findAll() {
        List<PurchaseRequestResponseDTO> list = purchaseRequestService.findAll()
                .stream()
                .map(this::toResponseDTO) // Reaproveita o método de conversão que já fizemos
                .toList();

        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseRequestResponseDTO> findById(@PathVariable Long id) {
        PurchaseRequest request = purchaseRequestService.findById(id);
        return ResponseEntity.ok(toResponseDTO(request));
    }

    @PostMapping
    public ResponseEntity<PurchaseRequestResponseDTO> create(
        @Valid @RequestBody PurchaseRequestRequestDTO dto,
        @AuthenticationPrincipal User loggedUser
    ){
        PurchaseRequest request = purchaseRequestService.create(dto, loggedUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponseDTO(request));
    }


    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<PurchaseRequestResponseDTO> approve(@PathVariable Long id){
        PurchaseRequest request = purchaseRequestService.approve(id);
        return ResponseEntity.ok(toResponseDTO(request));
    }

    @PatchMapping("/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<PurchaseRequestResponseDTO> receive(
            @PathVariable Long id,
            @AuthenticationPrincipal User loggedUser
    ){
        PurchaseRequest request = purchaseRequestService.receiveItem(id, loggedUser);
        return ResponseEntity.ok(toResponseDTO(request));
    }


    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<PurchaseRequestResponseDTO> cancel(
            @PathVariable Long id
    ){
        PurchaseRequest request = purchaseRequestService.cancelPurchaseRequest(id);
        return ResponseEntity.ok(toResponseDTO(request));
    }



    private PurchaseRequestResponseDTO toResponseDTO(PurchaseRequest request){
        return new PurchaseRequestResponseDTO(
                request.getId(),
                request.getProduct().getName(),
                request.getSupplier().getName(),
                request.getCreatedBy().getName(),
                request.getQuantity(),
                request.getStatus().name(),
                request.getCreatedAt()
        );
    }
}








