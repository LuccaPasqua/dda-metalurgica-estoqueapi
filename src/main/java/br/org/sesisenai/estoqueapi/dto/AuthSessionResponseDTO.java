package br.org.sesisenai.estoqueapi.dto;

import java.time.Instant;

// Resposta do login do navegador: o token vai só no cookie HttpOnly, nunca no corpo.
public record AuthSessionResponseDTO(
        UserResponseDTO user,
        Instant expiresAt
) {
}
