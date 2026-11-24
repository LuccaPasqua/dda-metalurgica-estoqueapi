package br.org.sesisenai.estoqueapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import br.org.sesisenai.estoqueapi.validation.ValidCnpj;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupplierRequestDTO(
        @Schema(description = "Razão social ou nome do fornecedor", example = "Ferramentas Sul Ltda")
        @NotBlank
        @Size(max = 255)
        String name,

        @Schema(description = "CNPJ opcional, com ou sem máscara", example = "11.222.333/0001-81")
        // Opcional; aceita com ou sem máscara e o formato alfanumérico.
        @ValidCnpj
        String document,

        @Schema(description = "Telefone ou e-mail de contato", example = "(47) 3333-4444")
        @NotBlank
        @Size(max = 255)
        String contact
) {
}
