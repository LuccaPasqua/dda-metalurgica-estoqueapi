package br.org.sesisenai.estoqueapi.exception;

// A requisição é válida, mas conflita com o estado atual dos dados
// (ex.: aprovar uma compra que não está pendente, saída maior que o saldo, código duplicado).
// Vira HTTP 409 Conflict. Dados mal formatados continuam sendo IllegalArgumentException (400).
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
