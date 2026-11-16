package br.org.sesisenai.estoqueapi.dto;

import java.time.LocalDateTime;
import br.org.sesisenai.estoqueapi.enums.RoleUser;

public record UserResponseDTO(
        Long id,
        String name,
        String email,
        RoleUser role,
        LocalDateTime createdAt,
        LocalDateTime deactivatedAt
) {
}
