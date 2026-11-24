package br.org.sesisenai.estoqueapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record ManufacturerRequestDTO(
    @Schema(description = "Nome do fabricante", example = "Sandvik")
    @NotBlank
    String name,

    @Schema(description = "Documento opcional", example = "12.345.678/0001-95")
    String document,

    @Schema(description = "Contato opcional", example = "vendas@fabricante.com")
    String contact
) { }
