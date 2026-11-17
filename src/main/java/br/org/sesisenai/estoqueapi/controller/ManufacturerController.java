package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.ManufacturerRequestDTO;
import br.org.sesisenai.estoqueapi.dto.ManufacturerResponseDTO;
import br.org.sesisenai.estoqueapi.service.ManufacturerService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/manufacturer")
@Tag(name="Manufacturer", description="Gerenciamento dos fabricantes.")
public class ManufacturerController {
    final private ManufacturerService manufacturerService;

    public ManufacturerController(ManufacturerService manufacturerService) {
        this.manufacturerService = manufacturerService;
    }

    @GetMapping
    public ResponseEntity<List<ManufacturerResponseDTO>> findAll(){
        List<ManufacturerResponseDTO> responseList = manufacturerService.findAll().stream()
            .map(ManufacturerResponseDTO::from)
            .toList();

        return ResponseEntity.ok(responseList);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ManufacturerResponseDTO> findById(@PathVariable Long id){
        return ResponseEntity.ok(ManufacturerResponseDTO.from(manufacturerService.findById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ManufacturerResponseDTO> create(@Valid @RequestBody ManufacturerRequestDTO dto)
    {
        ManufacturerResponseDTO response = ManufacturerResponseDTO.from(manufacturerService.create(dto));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ManufacturerResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody ManufacturerRequestDTO dto
    ){
        return ResponseEntity.ok(ManufacturerResponseDTO.from(manufacturerService.update(id, dto)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        manufacturerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
