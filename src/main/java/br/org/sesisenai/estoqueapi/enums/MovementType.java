package br.org.sesisenai.estoqueapi.enums;

public enum MovementType {
    IN("Entrada"),
    OUT("Saída");

    private final String label;

    MovementType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
