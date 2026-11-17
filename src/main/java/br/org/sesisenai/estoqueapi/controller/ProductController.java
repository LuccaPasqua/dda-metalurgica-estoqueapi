package br.org.sesisenai.estoqueapi.controller;

import br.org.sesisenai.estoqueapi.dto.ProductRequestDTO;
import br.org.sesisenai.estoqueapi.dto.ProductResponseDTO;
import br.org.sesisenai.estoqueapi.service.ProductService;
import br.org.sesisenai.estoqueapi.util.ResourceLocation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import br.org.sesisenai.estoqueapi.service.ProductService.ProductFilter;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/products")
@Tag(name = "Pastilhas (produtos)", description = "Cadastro dos produtos controlados no estoque.")
public class ProductController {

    final private ProductService productService;

    public ProductController(ProductService productService){
        this.productService = productService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Cadastra um produto (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "201", description = "Produto criado; o cabeçalho Location aponta para ele.")
    public ResponseEntity<ProductResponseDTO> create(@Valid @RequestBody ProductRequestDTO dto) {
        ProductResponseDTO response = ProductResponseDTO.from(productService.create(dto));
        return ResponseEntity.created(ResourceLocation.of(response.id())).body(response);
    }

    @GetMapping
    @Operation(summary = "Lista todos os produtos com saldo e situação do estoque")
    @ApiResponse(responseCode = "200", description = "Lista de produtos.")
    public ResponseEntity<Page<ProductResponseDTO>> findAll(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ){
        Page<ProductResponseDTO> responseList = productService.findAll(page, size)
                .map(ProductResponseDTO::from);

        return ResponseEntity.ok(responseList);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um produto pelo id")
    @ApiResponse(responseCode = "200", description = "Produto encontrado.")
    public ResponseEntity<ProductResponseDTO> findById(@PathVariable Long id){

        return ResponseEntity.ok(ProductResponseDTO.from(productService.findById(id)));
    }

    @GetMapping("/search")
    @Operation(summary = "Busca por código, nome ou descrição (vazio lista todos)")
    @ApiResponse(responseCode = "200", description = "Produtos que correspondem à busca.")
    public ResponseEntity<Page<ProductResponseDTO>> search(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) Long id,
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String description,
        @RequestParam(required = false) String code,
        @RequestParam(required = false) String unitOfMeasurement,
        @RequestParam(required = false) BigDecimal unitCost,
        @RequestParam(required = false) BigDecimal minStockLevel,

        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ){
        ProductFilter filter = new ProductFilter(id, name,description, code, unitOfMeasurement, unitCost, minStockLevel, q);
        Page<ProductResponseDTO> responsePage = productService.search(filter, page, size)
            .map(ProductResponseDTO::from);

        return ResponseEntity.ok(responsePage);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Atualiza todos os dados de um produto (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "200", description = "Produto atualizado.")
    public ResponseEntity<ProductResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequestDTO dto)
    {
        return ResponseEntity.ok(ProductResponseDTO.from(productService.update(id, dto)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Exclui um produto sem movimentações nem compras (ADMIN/MANAGER)")
    @ApiResponse(responseCode = "204", description = "Produto excluído.")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
