package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.SupplierRequestDTO;
import br.org.sesisenai.estoqueapi.dto.SupplierResponseDTO;
import br.org.sesisenai.estoqueapi.service.SupplierService;
import br.org.sesisenai.estoqueapi.util.ResourceLocation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/suppliers")
@Tag(name = "Fornecedores", description = "Cadastro dos fornecedores.")
public class SupplierController {
    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Cadastra um fornecedor; o CNPJ é opcional e validado (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "201", description = "Fornecedor criado; o cabeçalho Location aponta para ele.")
    public ResponseEntity<SupplierResponseDTO> create(@Valid @RequestBody SupplierRequestDTO dto){
        SupplierResponseDTO response = SupplierResponseDTO.from(supplierService.create(dto));
        return ResponseEntity.created(ResourceLocation.of(response.id())).body(response);
    }

    @GetMapping
    @Operation(summary = "Lista todos os fornecedores")
    @ApiResponse(responseCode = "200", description = "Lista de fornecedores.")
    public ResponseEntity<List<SupplierResponseDTO>> findAll(){
        List<SupplierResponseDTO> list = supplierService.findAll().stream()
                .map(SupplierResponseDTO::from)
                .toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um fornecedor pelo id")
    @ApiResponse(responseCode = "200", description = "Fornecedor encontrado.")
    public  ResponseEntity<SupplierResponseDTO> findById(@PathVariable Long id){
        return ResponseEntity.ok(SupplierResponseDTO.from(supplierService.findById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Atualiza todos os dados de um fornecedor (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "200", description = "Fornecedor atualizado.")
    public ResponseEntity<SupplierResponseDTO> update(@PathVariable Long id, @Valid @RequestBody SupplierRequestDTO dto){
        return ResponseEntity.ok(SupplierResponseDTO.from(supplierService.update(id, dto)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Exclui um fornecedor sem vínculos com movimentações, compras ou produtos (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "204", description = "Fornecedor excluído.")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        supplierService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
