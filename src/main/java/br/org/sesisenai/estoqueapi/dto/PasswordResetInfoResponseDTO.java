package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.entity.PasswordResetToken;

import java.time.LocalDateTime;

public record PasswordResetInfoResponseDTO(
        String name,
        String email,
        LocalDateTime expiresAt
) {
    public static PasswordResetInfoResponseDTO from(PasswordResetToken token) {
        return new PasswordResetInfoResponseDTO(
                token.getUser().getName(),
                token.getUser().getEmail(),
                token.getExpiresAt()
        );
    }
}
