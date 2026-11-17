package br.org.sesisenai.estoqueapi.security;

import br.org.sesisenai.estoqueapi.exception.TooManyLoginAttemptsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Proteção contra força bruta no login: depois de N senhas erradas para o mesmo e-mail/IP
// dentro da janela, novas tentativas ficam bloqueadas por um tempo (HTTP 429).
// Fica em memória: simples e suficiente para uma única instância da API.
@Component
public class LoginAttemptService {

    private static final int MAX_TRACKED_KEYS = 10_000;

    private final int maxAttempts;
    private final Duration lockDuration;
    private final Clock clock;
    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    @Autowired
    public LoginAttemptService(
            @Value("${app.auth.login.max-attempts:5}") int maxAttempts,
            @Value("${app.auth.login.lock-minutes:15}") long lockMinutes
    ) {
        this(maxAttempts, Duration.ofMinutes(lockMinutes), Clock.systemUTC());
    }

    LoginAttemptService(int maxAttempts, Duration lockDuration, Clock clock) {
        this.maxAttempts = maxAttempts;
        this.lockDuration = lockDuration;
        this.clock = clock;
    }

    public void checkAllowed(String key) {
        Attempt attempt = attempts.get(key);
        if (attempt == null || attempt.lockedUntil() == null) {
            return;
        }

        Instant now = clock.instant();
        if (now.isBefore(attempt.lockedUntil())) {
            throw new TooManyLoginAttemptsException(Duration.between(now, attempt.lockedUntil()));
        }
        attempts.remove(key);
    }

    public void recordFailure(String key) {
        Instant now = clock.instant();
        if (attempts.size() > MAX_TRACKED_KEYS) {
            removeExpired(now);
        }

        attempts.compute(key, (k, current) -> {
            Attempt attempt = current == null || isWindowOver(current, now)
                    ? new Attempt(0, now, null)
                    : current;

            int failures = attempt.failures() + 1;
            Instant lockedUntil = failures >= maxAttempts ? now.plus(lockDuration) : null;
            return new Attempt(failures, attempt.windowStart(), lockedUntil);
        });
    }

    public void recordSuccess(String key) {
        attempts.remove(key);
    }

    private boolean isWindowOver(Attempt attempt, Instant now) {
        if (attempt.lockedUntil() != null) {
            return !now.isBefore(attempt.lockedUntil());
        }
        return !now.isBefore(attempt.windowStart().plus(lockDuration));
    }

    private void removeExpired(Instant now) {
        attempts.entrySet().removeIf(entry -> isWindowOver(entry.getValue(), now));
    }

    private record Attempt(int failures, Instant windowStart, Instant lockedUntil) {
    }
}
