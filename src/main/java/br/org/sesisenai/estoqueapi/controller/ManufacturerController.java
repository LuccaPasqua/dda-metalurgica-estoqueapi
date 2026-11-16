package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.ManufacturerRequestDTO;
import br.org.sesisenai.estoqueapi.dto.ManufacturerResponseDTO;
import br.org.sesisenai.estoqueapi.entity.Manufacturer;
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
@Tag(name="Manufacturer", description="Gerenciamento dos manufatores.")
public class ManufacturerController {
    final private ManufacturerService manufacturerService;

    public ManufacturerController(ManufacturerService manufacturerService) {
        this.manufacturerService = manufacturerService;
    }

    @GetMapping
    public ResponseEntity<List<ManufacturerResponseDTO>> findAll(){
        List<Manufacturer> manufacturerList = manufacturerService.findAll();

        List<ManufacturerResponseDTO> responseList = manufacturerList.stream()
            .map(this::toResponseDTO)
            .toList();

        return ResponseEntity.ok(responseList);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ManufacturerResponseDTO> findById(@PathVariable Long id){
        Manufacturer manufacturer = manufacturerService.findById(id);
        ManufacturerResponseDTO response = toResponseDTO(manufacturer);
        return ResponseEntity.ok(response);
    }


    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ManufacturerResponseDTO> create(@Valid @RequestBody ManufacturerRequestDTO dto)
    {
        Manufacturer createManufacturer = manufacturerService.create(dto);
        ManufacturerResponseDTO response = toResponseDTO(createManufacturer);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ManufacturerResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody ManufacturerRequestDTO dto
    ){
        Manufacturer updateManufacturer = manufacturerService.update(id, dto);
        ManufacturerResponseDTO response = toResponseDTO(updateManufacturer);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ManufacturerResponseDTO> delet(@PathVariable Long id){
        manufacturerService.delete(id);
        return ResponseEntity.noContent().build();
    }


    private ManufacturerResponseDTO toResponseDTO(Manufacturer manufacturer) {
        return new ManufacturerResponseDTO(
                manufacturer.getId(),
                manufacturer.getName(),
                manufacturer.getDocument(),
                manufacturer.getContact(),
                manufacturer.getCreatedAt()
        );
    }
}
