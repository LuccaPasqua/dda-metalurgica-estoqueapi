package br.org.sesisenai.estoqueapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequestDTO(
        @Schema(description = "Nome da pastilha", example = "Pastilha CNMG 120408")
        @NotBlank
        @Size(max = 255)
        String name,

        @Schema(description = "Descrição opcional", example = "Pastilha de metal duro para torneamento de aço")
        @Size(max = 255)
        String description,

        @Schema(description = "Código interno único", example = "CNMG-120408")
        @NotBlank
        @Size(max = 255)
        String code,

        @Schema(description = "Unidade de medida", example = "UN")
        @NotBlank
        @Size(max = 255)
        String unitOfMeasurement,

        @Schema(description = "Custo unitário em reais", example = "38.90")
        @NotNull @PositiveOrZero
        BigDecimal unitCost,

        @Schema(description = "Estoque mínimo; abaixo dele é gerado alerta (0 = não monitorado)", example = "20")
        @NotNull @PositiveOrZero
        BigDecimal minStockLevel,

        @Schema(description = "Id do fabricante", example = "1")
        @NotNull
        Long manufacturerId,

        @Schema(description = "Id do fornecedor preferencial (opcional)", example = "2")
        // Opcional: fornecedor sugerido nos pedidos de reposição.
        Long preferredSupplierId
) { }
