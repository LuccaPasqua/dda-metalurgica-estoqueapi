package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.Manufacturer;

import java.time.LocalDateTime;

public record ManufacturerResponseDTO(
    Long id,
    String name,
    String document,
    String contact,
    LocalDateTime createdAt
) {
    public static ManufacturerResponseDTO from(Manufacturer manufacturer) {
        return new ManufacturerResponseDTO(
                manufacturer.getId(),
                manufacturer.getName(),
                manufacturer.getDocument(),
                manufacturer.getContact(),
                manufacturer.getCreatedAt()
        );
    }
}
