package br.org.sesisenai.estoqueapi.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PurchaseRequestRequestDTO(
        @NotNull
        Long productId,

        @NotNull
        Long supplierId,

        @NotNull @Positive
        BigDecimal quantity
){
}
