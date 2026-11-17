package br.org.sesisenai.estoqueapi.exception;

import java.time.Duration;

public class TooManyLoginAttemptsException extends RuntimeException {

    private final Duration retryAfter;

    public TooManyLoginAttemptsException(Duration retryAfter) {
        super("Muitas tentativas de login. Tente novamente em " + toMinutes(retryAfter) + " minuto(s).");
        this.retryAfter = retryAfter;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }

    private static long toMinutes(Duration duration) {
        return Math.max(1, (long) Math.ceil(duration.toSeconds() / 60.0));
    }
}
