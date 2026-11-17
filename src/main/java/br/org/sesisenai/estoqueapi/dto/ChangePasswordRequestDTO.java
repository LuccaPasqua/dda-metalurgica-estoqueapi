package br.org.sesisenai.estoqueapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequestDTO(
    @NotBlank String currentPassword,

    @NotBlank
    @Size(min = 6, max = 50, message = "A nova senha deve ter entre 6 e 50 caracteres.")
    String newPassword
) {}