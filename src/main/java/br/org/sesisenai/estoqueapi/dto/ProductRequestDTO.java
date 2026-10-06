package br.org.sesisenai.estoqueapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record ProductRequestDTO(

        @NotBlank
        String name,
        String description,
        String code,
        String unitOfMeasurement,
        BigDecimal unitCost,

        @NotNull @PositiveOrZero
        BigDecimal minStockLevel,
        Long manufacturerId
) { }
