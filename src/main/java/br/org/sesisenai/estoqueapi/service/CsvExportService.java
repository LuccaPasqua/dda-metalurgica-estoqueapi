package br.org.sesisenai.estoqueapi.service;

import br.org.sesisenai.estoqueapi.dto.ConsumptionItemDTO;
import br.org.sesisenai.estoqueapi.dto.ConsumptionReportDTO;
import br.org.sesisenai.estoqueapi.dto.ReplenishmentItemDTO;
import br.org.sesisenai.estoqueapi.entity.StockMovement;
import br.org.sesisenai.estoqueapi.util.CsvWriter;
import org.springframework.stereotype.Service;

import java.util.List;

// Relatórios em CSV para abrir no Excel / importar em outros sistemas (ex.: ERP).
@Service
public class CsvExportService {

    public CsvWriter movements(List<StockMovement> movements) {
        CsvWriter csv = new CsvWriter().row(
                "Data", "Tipo", "Motivo", "Código", "Pastilha", "Quantidade", "Unidade",
                "Fornecedor", "Referência", "Compra", "Usuário"
        );

        for (StockMovement movement : movements) {
            csv.row(
                    movement.getCreatedAt(),
                    movement.getType().getLabel(),
                    movement.getMotive().getLabel(),
                    movement.getProduct().getCode(),
                    movement.getProduct().getName(),
                    movement.getQuantity(),
                    movement.getProduct().getUnitOfMeasurement(),
                    movement.getSupplier() != null ? movement.getSupplier().getName() : null,
                    movement.getReference(),
                    movement.getPurchaseRequest() != null ? movement.getPurchaseRequest().getId() : null,
                    movement.getUser().getName()
            );
        }
        return csv;
    }

    public CsvWriter consumption(ConsumptionReportDTO report) {
        CsvWriter csv = new CsvWriter()
                .row("Relatório de consumo", report.from(), report.to())
                .row(
                        "Código", "Pastilha", "Unidade", "Consumo na produção", "Perdas", "Ajustes (saída)",
                        "Total de saídas", "Entradas", "Custo unitário", "Custo das saídas"
                );

        for (ConsumptionItemDTO item : report.items()) {
            csv.row(
                    item.code(), item.name(), item.unitOfMeasurement(), item.productionConsumption(), item.loss(),
                    item.adjustmentOut(), item.totalOut(), item.totalIn(), item.unitCost(), item.totalOutCost()
            );
        }

        csv.row("Total", null, null, report.totalProductionConsumption(), report.totalLoss(), null,
                report.totalOut(), report.totalIn(), null, report.totalOutCost());
        return csv;
    }

    public CsvWriter replenishment(List<ReplenishmentItemDTO> items) {
        CsvWriter csv = new CsvWriter().row(
                "Código", "Pastilha", "Situação", "Saldo", "Mínimo", "Estoque-alvo", "Já encomendado",
                "Sugestão de compra", "Unidade", "Custo unitário", "Custo estimado", "Fornecedor", "Contato"
        );

        for (ReplenishmentItemDTO item : items) {
            csv.row(
                    item.code(), item.name(), statusLabel(item), item.currentQuantity(), item.minStockLevel(),
                    item.targetQuantity(), item.openPurchaseQuantity(), item.suggestedQuantity(),
                    item.unitOfMeasurement(), item.unitCost(), item.estimatedCost(), item.supplierName(),
                    item.supplierContact()
            );
        }
        return csv;
    }

    private static String statusLabel(ReplenishmentItemDTO item) {
        return switch (item.status()) {
            case CRITICAL -> "Crítico";
            case ATTENTION -> "Atenção";
            case OK -> "OK";
        };
    }
}
