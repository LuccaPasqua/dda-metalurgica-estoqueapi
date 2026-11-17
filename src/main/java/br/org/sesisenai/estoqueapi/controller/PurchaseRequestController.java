package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.PurchaseRequestBatchRequestDTO;
import br.org.sesisenai.estoqueapi.dto.PurchaseRequestRequestDTO;
import br.org.sesisenai.estoqueapi.dto.PurchaseRequestResponseDTO;
import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.StatusPurchaseRequest;
import br.org.sesisenai.estoqueapi.service.IdempotencyService;
import br.org.sesisenai.estoqueapi.service.PurchaseRequestService;
import br.org.sesisenai.estoqueapi.util.ResourceLocation;
import com.fasterxml.jackson.core.type.TypeReference;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static br.org.sesisenai.estoqueapi.config.ApiVersionConfig.API_V1;

@RestController
@RequestMapping("/purchase-requests")
@Tag(name = "Requisições de compra", description = "Solicitação, aprovação, recebimento e cancelamento de compras.")
public class PurchaseRequestController {

    private static final String IDEMPOTENCY_KEY_DESCRIPTION =
            "Chave única da operação (ex.: um UUID). Reenviar a mesma chave não cria a requisição de novo.";

    private final PurchaseRequestService purchaseRequestService;
    private final IdempotencyService idempotencyService;

    public PurchaseRequestController(PurchaseRequestService purchaseRequestService, IdempotencyService idempotencyService) {
        this.purchaseRequestService = purchaseRequestService;
        this.idempotencyService = idempotencyService;
    }

    @GetMapping
    @Operation(summary = "Lista as requisições (mais recentes primeiro), com filtro opcional por status")
    @ApiResponse(responseCode = "200", description = "Lista de requisições de compra.")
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
    @Operation(summary = "Busca uma requisição de compra pelo id")
    @ApiResponse(responseCode = "200", description = "Requisição encontrada.")
    public ResponseEntity<PurchaseRequestResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(PurchaseRequestResponseDTO.from(purchaseRequestService.findById(id)));
    }

    @PostMapping
    @Operation(summary = "Cria uma requisição de compra com status PENDING (idempotente com Idempotency-Key)")
    @ApiResponse(responseCode = "201", description = "Requisição criada; o cabeçalho Location aponta para ela.")
    public ResponseEntity<PurchaseRequestResponseDTO> create(
        @Parameter(description = IDEMPOTENCY_KEY_DESCRIPTION, example = "0b8e6d52-91f4-4c2e-8a1d-7f3c5e9b2a64")
        @RequestHeader(value = IdempotencyService.HEADER, required = false) String idempotencyKey,
        @Valid @RequestBody PurchaseRequestRequestDTO dto,
        @AuthenticationPrincipal User loggedUser
    ){
        return idempotencyService.execute(
                idempotencyKey, loggedUser, "POST " + API_V1 + "/purchase-requests", dto,
                new TypeReference<PurchaseRequestResponseDTO>() {},
                () -> {
                    PurchaseRequestResponseDTO response = PurchaseRequestResponseDTO.from(purchaseRequestService.create(dto, loggedUser));
                    return ResponseEntity.created(ResourceLocation.of(response.id())).body(response);
                });
    }

    @PostMapping("/batch")
    @Operation(summary = "Cria várias requisições de uma vez, tudo ou nada (idempotente com Idempotency-Key)")
    @ApiResponse(responseCode = "201", description = "Requisições criadas.")
    public ResponseEntity<List<PurchaseRequestResponseDTO>> createBatch(
        @Parameter(description = IDEMPOTENCY_KEY_DESCRIPTION, example = "c41f0e83-5a27-4d6b-b9e2-18a7d3f6c905")
        @RequestHeader(value = IdempotencyService.HEADER, required = false) String idempotencyKey,
        @Valid @RequestBody PurchaseRequestBatchRequestDTO dto,
        @AuthenticationPrincipal User loggedUser
    ){
        return idempotencyService.execute(
                idempotencyKey, loggedUser, "POST " + API_V1 + "/purchase-requests/batch", dto,
                new TypeReference<List<PurchaseRequestResponseDTO>>() {},
                () -> {
                    List<PurchaseRequestResponseDTO> created = purchaseRequestService.createBatch(dto.items(), loggedUser)
                            .stream()
                            .map(PurchaseRequestResponseDTO::from)
                            .toList();
                    return ResponseEntity.status(HttpStatus.CREATED).body(created);
                });
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Aprova uma requisição PENDING (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "200", description = "Requisição aprovada.")
    public ResponseEntity<PurchaseRequestResponseDTO> approve(@PathVariable Long id){
        return ResponseEntity.ok(PurchaseRequestResponseDTO.from(purchaseRequestService.approve(id)));
    }

    @PatchMapping("/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Marca uma requisição APPROVED como recebida e gera a entrada no estoque (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "200", description = "Requisição recebida e estoque atualizado.")
    public ResponseEntity<PurchaseRequestResponseDTO> receive(
            @PathVariable Long id,
            @AuthenticationPrincipal User loggedUser
    ){
        return ResponseEntity.ok(PurchaseRequestResponseDTO.from(purchaseRequestService.receiveItem(id, loggedUser)));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Cancela uma requisição PENDING ou APPROVED (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "200", description = "Requisição cancelada.")
    public ResponseEntity<PurchaseRequestResponseDTO> cancel(
            @PathVariable Long id
    ){
        return ResponseEntity.ok(PurchaseRequestResponseDTO.from(purchaseRequestService.cancelPurchaseRequest(id)));
    }
}
