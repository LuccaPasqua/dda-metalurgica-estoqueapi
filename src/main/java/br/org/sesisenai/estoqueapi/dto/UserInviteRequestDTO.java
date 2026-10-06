package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.enums.RoleUser;
import br.org.sesisenai.estoqueapi.enums.StatusInviteRequest;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UserInviteRequestDTO(

        @NotBlank
        Long invitedByUserId,

        @NotBlank @Email
        String email,

        @NotNull
        RoleUser role
//        StatusInviteRequest status
) {
}
