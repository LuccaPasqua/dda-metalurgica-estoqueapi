package br.org.sesisenai.estoqueapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequestDTO(
        @Schema(description = "E-mail do usuário", example = "gestor@dda.local")
        @NotBlank @Email
        String email,

        @Schema(description = "Senha", example = "senha123")
        @NotBlank
        String password
) {
    // Espaços digitados sem querer não podem reprovar a validação do e-mail.
    public LoginRequestDTO {
        email = email != null ? email.trim() : null;
    }
}
