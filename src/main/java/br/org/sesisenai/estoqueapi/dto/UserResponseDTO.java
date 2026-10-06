package br.org.sesisenai.estoqueapi.dto;

public record UserResponseDTO(
        Long id,
        String hashedPassword,
        String name,
        String email,
        String role,
        String createdAt
) {
}
