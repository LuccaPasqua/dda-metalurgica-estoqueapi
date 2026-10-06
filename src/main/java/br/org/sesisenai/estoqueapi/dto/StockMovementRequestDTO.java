package br.org.sesisenai.estoqueapi.dto;

import br.org.sesisenai.estoqueapi.enums.TypeStockMovement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record StockMovementRequestDTO(
        @NotNull(message="O ID do produto é obrigatório.")
        Long productId,

        Long supplierId, // Opcional (pode ser null dependendo do motivo)

        Long purchaseRequestId, // Opcional

        @NotNull(message="O tipo da movimentação não pode ficar vazio.")
        TypeStockMovement type, // IN ou OUT

        @NotBlank(message = "O motivo da movimentação não pode ficar vazio.")
        String motive, // Ex: "Compra", "Ajuste de inventário", "Descarte"
        String reference, // Nota fiscal, código de lote, etc.

        @NotNull(message = "A quantidade é obrigatória")
        @Positive(message="A quantidade deve ser estritamente maior que zero")
        BigDecimal quantity
) {
}
