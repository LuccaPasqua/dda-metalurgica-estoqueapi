package br.org.sesisenai.estoqueapi.dto;

public record SupplierResponseDTO(
        Long id,
        String name,
        String document,
        String contact
) {
}
