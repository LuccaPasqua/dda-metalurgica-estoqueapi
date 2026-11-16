package br.org.sesisenai.estoqueapi.dto;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.br.CNPJ;

public record SupplierRequestDTO(
        @NotBlank
        String name,

        @CNPJ
        String document,

        @NotBlank
        String contact
) {
}
