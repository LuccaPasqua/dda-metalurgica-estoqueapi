package br.org.sesisenai.estoqueapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthRegisterViaInviteRequestDTO(
        @NotBlank
        @Size(max=255)
        String name,

        @NotBlank
        @Size(min=6, max=50, message="Senha deve ter entre 6 e 50 caracteres.")
        String password,

        @NotBlank
        String token
) {
}
