package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.UserInvite;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import br.org.sesisenai.estoqueapi.enums.StatusInviteRequest;

import java.time.LocalDateTime;

// O link só é devolvido na criação, para o admin repassar ao convidado.
public record CreateInviteResponseDTO(
        Long id,
        Long invitedByUserId,
        String email,
        RoleUser role,
        StatusInviteRequest status,
        LocalDateTime expiresAt,
        LocalDateTime createdAt,
        String inviteLink
) {
    public static CreateInviteResponseDTO from(UserInvite invite, String inviteLink) {
        return new CreateInviteResponseDTO(
                invite.getId(),
                invite.getInvitedBy().getId(),
                invite.getEmail(),
                invite.getRole(),
                invite.getStatus(),
                invite.getExpiresAt(),
                invite.getCreatedAt(),
                inviteLink
        );
    }
}
