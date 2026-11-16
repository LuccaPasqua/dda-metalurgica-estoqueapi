package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.SupplierRequestDTO;
import br.org.sesisenai.estoqueapi.dto.SupplierResponseDTO;
import br.org.sesisenai.estoqueapi.entity.Supplier;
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
        Supplier supplier = supplierService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponseDTO(supplier));
    }

    @GetMapping
    public ResponseEntity<List<SupplierResponseDTO>> findAll(){
        List<SupplierResponseDTO> list = supplierService.findAll().stream()
                .map(this::toResponseDTO)
                .toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    public  ResponseEntity<SupplierResponseDTO> findById(@PathVariable Long id){
        Supplier supplier = supplierService.findById(id);
        return ResponseEntity.ok(toResponseDTO(supplier));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<SupplierResponseDTO> update(@PathVariable Long id, @Valid @RequestBody SupplierRequestDTO dto){
        Supplier updateSupplier = supplierService.update(id, dto);
        return ResponseEntity.ok(toResponseDTO(updateSupplier));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        supplierService.delete(id);
        return ResponseEntity.noContent().build();
    }


    private SupplierResponseDTO toResponseDTO(Supplier supplier){
        return new SupplierResponseDTO(
                supplier.getId(),
                supplier.getName(),
                supplier.getDocument(),
                supplier.getContact()
        );
    }
}
