package br.org.sesisenai.estoqueapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequestDTO(
    @Schema(description = "Senha atual", example = "senha123")
    @NotBlank String currentPassword,

    @Schema(description = "Nova senha (6 a 50 caracteres)", example = "novaSenha456")
    @NotBlank
    @Size(min = 6, max = 50, message = "A nova senha deve ter entre 6 e 50 caracteres.")
    String newPassword
) {}