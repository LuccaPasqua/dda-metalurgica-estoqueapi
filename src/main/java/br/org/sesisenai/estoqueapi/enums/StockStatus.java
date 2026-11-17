package br.org.sesisenai.estoqueapi.enums;

import java.math.BigDecimal;

// Regra única da situação do estoque, usada na listagem de pastilhas, no painel e nos relatórios.
public enum StockStatus {
    CRITICAL,   // no mínimo ou abaixo dele (mesmo critério que dispara o alerta)
    ATTENTION,  // até 20% acima do mínimo: hora de planejar a compra
    OK;

    // Margem acima do estoque mínimo considerada "atenção".
    public static final BigDecimal ATTENTION_FACTOR = new BigDecimal("1.2");

    public static StockStatus of(BigDecimal currentQuantity, BigDecimal minStockLevel) {
        // Sem estoque mínimo configurado o item não é monitorado (o AlertService segue a mesma regra).
        if (minStockLevel == null || minStockLevel.signum() <= 0) {
            return OK;
        }

        BigDecimal current = currentQuantity != null ? currentQuantity : BigDecimal.ZERO;

        if (current.compareTo(minStockLevel) <= 0) {
            return CRITICAL;
        }
        if (current.compareTo(minStockLevel.multiply(ATTENTION_FACTOR)) <= 0) {
            return ATTENTION;
        }
        return OK;
    }
}
