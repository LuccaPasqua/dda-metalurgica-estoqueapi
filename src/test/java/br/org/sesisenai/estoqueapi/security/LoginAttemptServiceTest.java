package br.org.sesisenai.estoqueapi.security;

import br.org.sesisenai.estoqueapi.exception.TooManyLoginAttemptsException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginAttemptServiceTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-11-16T12:00:00Z"));
    private final LoginAttemptService service = new LoginAttemptService(3, Duration.ofMinutes(15), clock);

    @Test
    void bloqueiaDepoisDoLimiteDeFalhas() {
        failTimes("joao@dda.com|127.0.0.1", 3);

        TooManyLoginAttemptsException error = assertThrows(TooManyLoginAttemptsException.class,
                () -> service.checkAllowed("joao@dda.com|127.0.0.1"));
        assertThat(error.getRetryAfter()).isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void liberaDepoisDoTempoDeBloqueio() {
        failTimes("joao@dda.com|127.0.0.1", 3);
        clock.advance(Duration.ofMinutes(16));

        assertDoesNotThrow(() -> service.checkAllowed("joao@dda.com|127.0.0.1"));
    }

    @Test
    void loginCertoZeraAsFalhas() {
        failTimes("joao@dda.com|127.0.0.1", 2);
        service.recordSuccess("joao@dda.com|127.0.0.1");
        failTimes("joao@dda.com|127.0.0.1", 2);

        assertDoesNotThrow(() -> service.checkAllowed("joao@dda.com|127.0.0.1"));
    }

    @Test
    void bloqueioValeSoParaAQuelaChave() {
        failTimes("joao@dda.com|127.0.0.1", 3);

        assertDoesNotThrow(() -> service.checkAllowed("maria@dda.com|127.0.0.1"));
    }

    private void failTimes(String key, int times) {
        for (int i = 0; i < times; i++) {
            service.recordFailure(key);
        }
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        private MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
