package br.org.sesisenai.estoqueapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthRegisterViaInviteRequestDTO(
        @Schema(description = "Nome completo", example = "Maria Souza")
        @NotBlank
        @Size(max=255)
        String name,

        @Schema(description = "Senha (6 a 50 caracteres)", example = "senha123")
        @NotBlank
        @Size(min=6, max=50, message="Senha deve ter entre 6 e 50 caracteres.")
        String password,

        @Schema(description = "Token recebido no link do convite", example = "q8Zr3...")
        @NotBlank
        String token
) {
}
