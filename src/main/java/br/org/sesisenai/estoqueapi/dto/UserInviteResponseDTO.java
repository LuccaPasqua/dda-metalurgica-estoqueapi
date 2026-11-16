package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.UserInvite;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import br.org.sesisenai.estoqueapi.enums.StatusInviteRequest;

import java.time.LocalDateTime;

public record UserInviteResponseDTO(
        Long id,
        Long invitedByUserId,
        String invitedByName,
        String email,
        RoleUser role,
        StatusInviteRequest status,
        LocalDateTime expiresAt,
        LocalDateTime createdAt
) {
    public static UserInviteResponseDTO from(UserInvite invite) {
        return new UserInviteResponseDTO(
                invite.getId(),
                invite.getInvitedBy().getId(),
                invite.getInvitedBy().getName(),
                invite.getEmail(),
                invite.getRole(),
                invite.getStatus(),
                invite.getExpiresAt(),
                invite.getCreatedAt()
        );
    }
}
