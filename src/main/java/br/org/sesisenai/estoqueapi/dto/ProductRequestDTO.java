package br.org.sesisenai.estoqueapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequestDTO(
        @NotBlank
        @Size(max = 255)
        String name,

        @Size(max = 255)
        String description,

        @NotBlank
        @Size(max = 255)
        String code,

        @NotBlank
        @Size(max = 255)
        String unitOfMeasurement,

        @NotNull @PositiveOrZero
        BigDecimal unitCost,

        @NotNull @PositiveOrZero
        BigDecimal minStockLevel,

        @NotNull
        Long manufacturerId,

        // Opcional: fornecedor sugerido nos pedidos de reposição.
        Long preferredSupplierId
) { }
