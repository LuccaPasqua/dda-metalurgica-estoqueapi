package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.enums.RoleUser;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UserInviteRequestDTO(
        @NotBlank @Email
        String email,

        @NotNull
        RoleUser role
) {
    public UserInviteRequestDTO {
        email = email != null ? email.trim() : null;
    }
}
