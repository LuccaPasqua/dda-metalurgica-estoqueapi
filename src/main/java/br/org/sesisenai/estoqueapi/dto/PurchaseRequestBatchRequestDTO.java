package br.org.sesisenai.estoqueapi.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

// "Gerar pedidos" da tela de alertas: várias requisições criadas numa única transação.
public record PurchaseRequestBatchRequestDTO(
        @NotEmpty(message = "Selecione ao menos um item.")
        @Size(max = 100)
        List<@Valid PurchaseRequestRequestDTO> items
) {
}
