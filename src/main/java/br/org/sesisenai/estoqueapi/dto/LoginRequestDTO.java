package br.org.sesisenai.estoqueapi.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequestDTO(
        @NotBlank @Email
        String email,

        @NotBlank
        String password
) {
    // Espaços digitados sem querer não podem reprovar a validação do e-mail.
    public LoginRequestDTO {
        email = email != null ? email.trim() : null;
    }
}
