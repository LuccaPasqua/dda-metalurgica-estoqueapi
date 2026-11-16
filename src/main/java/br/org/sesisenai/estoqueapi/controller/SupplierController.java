package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.SupplierRequestDTO;
import br.org.sesisenai.estoqueapi.dto.SupplierResponseDTO;
import br.org.sesisenai.estoqueapi.service.SupplierService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
@Tag(name="Supplier", description="Gerenciamento dos fornecedores.")
public class SupplierController {
    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<SupplierResponseDTO> create(@Valid @RequestBody SupplierRequestDTO dto){
        return ResponseEntity.status(HttpStatus.CREATED).body(SupplierResponseDTO.from(supplierService.create(dto)));
    }

    @GetMapping
    public ResponseEntity<List<SupplierResponseDTO>> findAll(){
        List<SupplierResponseDTO> list = supplierService.findAll().stream()
                .map(SupplierResponseDTO::from)
                .toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    public  ResponseEntity<SupplierResponseDTO> findById(@PathVariable Long id){
        return ResponseEntity.ok(SupplierResponseDTO.from(supplierService.findById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<SupplierResponseDTO> update(@PathVariable Long id, @Valid @RequestBody SupplierRequestDTO dto){
        return ResponseEntity.ok(SupplierResponseDTO.from(supplierService.update(id, dto)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        supplierService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
