package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.ManufacturerRequestDTO;
import br.org.sesisenai.estoqueapi.dto.ManufacturerResponseDTO;
import br.org.sesisenai.estoqueapi.service.ManufacturerService;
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
@RequestMapping("/manufacturers")
@Tag(name = "Fabricantes", description = "Cadastro dos fabricantes das pastilhas.")
public class ManufacturerController {
    final private ManufacturerService manufacturerService;

    public ManufacturerController(ManufacturerService manufacturerService) {
        this.manufacturerService = manufacturerService;
    }

    @GetMapping
    @Operation(summary = "Lista todos os fabricantes")
    @ApiResponse(responseCode = "200", description = "Lista de fabricantes.")
    public ResponseEntity<List<ManufacturerResponseDTO>> findAll(){
        List<ManufacturerResponseDTO> responseList = manufacturerService.findAll().stream()
            .map(ManufacturerResponseDTO::from)
            .toList();

        return ResponseEntity.ok(responseList);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um fabricante pelo id")
    @ApiResponse(responseCode = "200", description = "Fabricante encontrado.")
    public ResponseEntity<ManufacturerResponseDTO> findById(@PathVariable Long id){
        return ResponseEntity.ok(ManufacturerResponseDTO.from(manufacturerService.findById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Cadastra um fabricante (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "201", description = "Fabricante criado; o cabeçalho Location aponta para ele.")
    public ResponseEntity<ManufacturerResponseDTO> create(@Valid @RequestBody ManufacturerRequestDTO dto)
    {
        ManufacturerResponseDTO response = ManufacturerResponseDTO.from(manufacturerService.create(dto));
        return ResponseEntity.created(ResourceLocation.of(response.id())).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Atualiza todos os dados de um fabricante (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "200", description = "Fabricante atualizado.")
    public ResponseEntity<ManufacturerResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody ManufacturerRequestDTO dto
    ){
        return ResponseEntity.ok(ManufacturerResponseDTO.from(manufacturerService.update(id, dto)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Exclui um fabricante sem produtos vinculados (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "204", description = "Fabricante excluído.")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        manufacturerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
