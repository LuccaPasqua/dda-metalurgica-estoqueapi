package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.UserInvite;
import br.org.sesisenai.estoqueapi.enums.RoleUser;

import java.time.LocalDateTime;

public record InviteInfoResponseDTO(
        String email,
        RoleUser role,
        LocalDateTime expiresAt
) {
    public static InviteInfoResponseDTO from(UserInvite invite) {
        return new InviteInfoResponseDTO(invite.getEmail(), invite.getRole(), invite.getExpiresAt());
    }
}
