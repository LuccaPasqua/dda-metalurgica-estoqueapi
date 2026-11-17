package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.validation.ValidCnpj;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupplierRequestDTO(
        @NotBlank
        @Size(max = 255)
        String name,

        // Opcional; aceita com ou sem máscara e o formato alfanumérico.
        @ValidCnpj
        String document,

        @NotBlank
        @Size(max = 255)
        String contact
) {
}
