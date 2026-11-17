package br.org.sesisenai.estoqueapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PurchaseRequestRequestDTO(
        @Schema(description = "Id do produto", example = "1")
        @NotNull
        Long productId,

        @Schema(description = "Id do fornecedor", example = "2")
        @NotNull
        Long supplierId,

        @Schema(description = "Quantidade a comprar, maior que zero", example = "50")
        @NotNull @Positive
        BigDecimal quantity
){
}
