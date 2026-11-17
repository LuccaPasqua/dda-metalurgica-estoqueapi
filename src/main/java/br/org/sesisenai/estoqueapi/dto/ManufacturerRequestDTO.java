package br.org.sesisenai.estoqueapi.dto;

import jakarta.validation.constraints.NotBlank;

public record ManufacturerRequestDTO(
    @NotBlank
    String name,

    String document,

    String contact
) { }
