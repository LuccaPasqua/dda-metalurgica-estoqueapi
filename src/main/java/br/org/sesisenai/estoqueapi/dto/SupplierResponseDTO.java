package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.Supplier;

import java.time.LocalDateTime;

public record SupplierResponseDTO(
        Long id,
        String name,
        String document,
        String contact,
        LocalDateTime createdAt
) {
    public static SupplierResponseDTO from(Supplier supplier) {
        return new SupplierResponseDTO(
                supplier.getId(),
                supplier.getName(),
                supplier.getDocument(),
                supplier.getContact(),
                supplier.getCreatedAt()
        );
    }
}
