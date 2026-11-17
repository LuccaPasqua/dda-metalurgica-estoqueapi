package br.org.sesisenai.estoqueapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

// "Gerar pedidos" da tela de alertas: várias requisições criadas numa única transação.
public record PurchaseRequestBatchRequestDTO(
        @Schema(description = "De 1 a 100 itens; se um falhar, nenhum é criado")
        @NotEmpty(message = "Selecione ao menos um item.")
        @Size(max = 100)
        List<@Valid PurchaseRequestRequestDTO> items
) {
}
