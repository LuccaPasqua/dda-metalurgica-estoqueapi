package br.org.sesisenai.estoqueapi.exception;

// A mesma Idempotency-Key foi reenviada com outro corpo ou para outro endpoint (HTTP 422).
public class IdempotencyKeyReuseException extends RuntimeException {
    public IdempotencyKeyReuseException(String message) {
        super(message);
    }
}
