package br.org.sesisenai.estoqueapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UserInviteRequestDTO(
        @Schema(description = "E-mail de quem será convidado", example = "novo.operador@dda.local")
        @NotBlank @Email
        String email,

        @Schema(description = "Perfil do novo usuário", example = "OPERATOR")
        @NotNull
        RoleUser role
) {
    public UserInviteRequestDTO {
        email = email != null ? email.trim() : null;
    }
}
