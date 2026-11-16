package br.org.sesisenai.estoqueapi.dto;

import java.time.LocalDateTime;

public record PasswordResetLinkResponseDTO(
        String resetLink,
        LocalDateTime expiresAt
) {
}
