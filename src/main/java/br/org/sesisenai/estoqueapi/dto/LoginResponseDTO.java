package br.org.sesisenai.estoqueapi.dto;

import java.time.Instant;

// Resposta de POST /api/auth/token: o token no corpo, para Swagger e integrações (ERP).
public record LoginResponseDTO(
        String token,
        Instant expiresAt
) {
}
