package br.org.sesisenai.estoqueapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import br.org.sesisenai.estoqueapi.enums.MotiveStockMovement;
import br.org.sesisenai.estoqueapi.enums.MovementType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record StockMovementRequestDTO(
        @Schema(description = "Id do produto", example = "1")
        @NotNull(message="O ID do produto é obrigatório.")
        Long productId,

        @Schema(description = "Id do fornecedor (opcional)", example = "2")
        Long supplierId, // Opcional (pode ser null dependendo do motivo)

        @Schema(description = "Não use: a entrada de uma compra é gerada ao receber a requisição")
        Long purchaseRequestId, // Opcional

        @Schema(description = "IN = entrada, OUT = saída", example = "OUT")
        @NotNull(message="O tipo da movimentação não pode ficar vazio.")
        MovementType type, // IN ou OUT

        @Schema(description = "PURCHASE (só IN), PRODUCTION_CONSUMPTION e LOSS (só OUT), INVENTORY_ADJUSTMENT (ambos)", example = "PRODUCTION_CONSUMPTION")
        @NotNull(message = "O motivo da movimentação não pode ficar vazio.")
        MotiveStockMovement motive, // Ex: "Compra", "Ajuste de inventário", "Descarte"
        @Schema(description = "Nota fiscal, lote ou ordem de produção (opcional)", example = "OP-2026-118")
        String reference, // Nota fiscal, código de lote, etc.

        @Schema(description = "Quantidade movimentada, maior que zero", example = "5")
        @NotNull(message = "A quantidade é obrigatória")
        @Positive(message="A quantidade deve ser estritamente maior que zero")
        BigDecimal quantity
) {
}
