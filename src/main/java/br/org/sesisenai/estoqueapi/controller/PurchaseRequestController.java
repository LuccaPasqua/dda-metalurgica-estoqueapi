package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.PurchaseRequestBatchRequestDTO;
import br.org.sesisenai.estoqueapi.dto.PurchaseRequestRequestDTO;
import br.org.sesisenai.estoqueapi.dto.PurchaseRequestResponseDTO;
import br.org.sesisenai.estoqueapi.entity.PurchaseRequest;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.StatusPurchaseRequest;
import br.org.sesisenai.estoqueapi.service.PurchaseRequestService;
import io.swagger.v3.oas.annotations.Operation;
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
    public ResponseEntity<List<PurchaseRequestResponseDTO>> findAll(
            @RequestParam(required = false) StatusPurchaseRequest status
    ) {
        List<PurchaseRequestResponseDTO> list = purchaseRequestService.findAll(status)
                .stream()
                .map(PurchaseRequestResponseDTO::from)
                .toList();

        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseRequestResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(PurchaseRequestResponseDTO.from(purchaseRequestService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<PurchaseRequestResponseDTO> create(
        @Valid @RequestBody PurchaseRequestRequestDTO dto,
        @AuthenticationPrincipal User loggedUser
    ){
        PurchaseRequest request = purchaseRequestService.create(dto, loggedUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(PurchaseRequestResponseDTO.from(request));
    }

    @PostMapping("/batch")
    @Operation(summary = "Cria várias solicitações de uma vez (tudo ou nada)")
    public ResponseEntity<List<PurchaseRequestResponseDTO>> createBatch(
        @Valid @RequestBody PurchaseRequestBatchRequestDTO dto,
        @AuthenticationPrincipal User loggedUser
    ){
        List<PurchaseRequestResponseDTO> created = purchaseRequestService.createBatch(dto.items(), loggedUser)
                .stream()
                .map(PurchaseRequestResponseDTO::from)
                .toList();
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<PurchaseRequestResponseDTO> approve(@PathVariable Long id){
        return ResponseEntity.ok(PurchaseRequestResponseDTO.from(purchaseRequestService.approve(id)));
    }

    @PatchMapping("/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Marca como recebida e gera a entrada no estoque automaticamente")
    public ResponseEntity<PurchaseRequestResponseDTO> receive(
            @PathVariable Long id,
            @AuthenticationPrincipal User loggedUser
    ){
        return ResponseEntity.ok(PurchaseRequestResponseDTO.from(purchaseRequestService.receiveItem(id, loggedUser)));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<PurchaseRequestResponseDTO> cancel(
            @PathVariable Long id
    ){
        return ResponseEntity.ok(PurchaseRequestResponseDTO.from(purchaseRequestService.cancelPurchaseRequest(id)));
    }
}
