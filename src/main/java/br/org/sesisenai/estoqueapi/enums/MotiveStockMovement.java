package br.org.sesisenai.estoqueapi.enums;

public enum MotiveStockMovement {
    PURCHASE("Compra"),
    PRODUCTION_CONSUMPTION("Consumo na produção"),
    LOSS("Perda"),
    INVENTORY_ADJUSTMENT("Ajuste de inventário");

    private final String label;

    MotiveStockMovement(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    // Compra só entra, consumo e perda só saem; ajuste de inventário corrige para os dois lados.
    public boolean isAllowedFor(MovementType type) {
        return switch (this) {
            case PURCHASE -> type == MovementType.IN;
            case PRODUCTION_CONSUMPTION, LOSS -> type == MovementType.OUT;
            case INVENTORY_ADJUSTMENT -> true;
        };
    }
}
