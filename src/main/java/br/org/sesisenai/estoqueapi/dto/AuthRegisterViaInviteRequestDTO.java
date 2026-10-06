package br.org.sesisenai.estoqueapi.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AuthRegisterViaInviteRequestDTO(
        @NotBlank
        String name,

        @NotNull
        String password,

        @NotBlank
        String token
) {
}
