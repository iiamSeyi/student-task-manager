package com.codej.studenttaskmanager.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.codej.studenttaskmanager.config.AiProperties;
import com.codej.studenttaskmanager.priority.MutableClock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

class AiCallLimiterTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-11-24T12:00:00Z"));
    private final Map<String, Long> counts = new HashMap<>();
    private final ClaudeGateway gateway = mock(ClaudeGateway.class);

    @BeforeEach
    void setUp() {
        when(gateway.isEnabled()).thenReturn(true);
    }

    private AiCallLimiter limiter(int perUser, int total) {
        return new AiCallLimiter((key, expiresAt) -> counts.merge(key, 1L, Long::sum), gateway,
                new AiProperties(true, "k", "m", 5, perUser, total), clock);
    }

    @Test
    void allowsCallsUpToThePerUserLimitThenDenies() {
        AiCallLimiter limiter = limiter(2, 100);

        assertThat(limiter.tryAcquire("u1")).isTrue();
        assertThat(limiter.tryAcquire("u1")).isTrue();
        assertThat(limiter.tryAcquire("u1")).isFalse();
        assertThat(limiter.tryAcquire("u2")).isTrue();
    }

    @Test
    void deniesEveryoneOnceTheTotalLimitIsReached() {
        AiCallLimiter limiter = limiter(10, 2);

        assertThat(limiter.tryAcquire("u1")).isTrue();
        assertThat(limiter.tryAcquire("u2")).isTrue();
        assertThat(limiter.tryAcquire("u3")).isFalse();
    }

    @Test
    void aUserOverTheirLimitDoesNotUseUpTheTotal() {
        AiCallLimiter limiter = limiter(1, 2);

        limiter.tryAcquire("u1");
        limiter.tryAcquire("u1");
        limiter.tryAcquire("u1");

        assertThat(limiter.tryAcquire("u2")).isTrue();
    }

    @Test
    void limitsResetTheNextDay() {
        AiCallLimiter limiter = limiter(1, 1);
        limiter.tryAcquire("u1");
        assertThat(limiter.tryAcquire("u1")).isFalse();

        clock.advance(Duration.ofDays(1));

        assertThat(limiter.tryAcquire("u1")).isTrue();
    }

    @Test
    void aDisabledAiIsDeniedWithoutCounting() {
        when(gateway.isEnabled()).thenReturn(false);

        assertThat(limiter(5, 5).tryAcquire("u1")).isFalse();
        assertThat(counts).isEmpty();
    }

    @Test
    void deniesWhenTheCounterCannotBeRead() {
        AiCallLimiter limiter = new AiCallLimiter((key, expiresAt) -> {
            throw new DataAccessResourceFailureException("down");
        }, gateway, new AiProperties(true, "k", "m", 5, 5, 5), clock);

        assertThat(limiter.tryAcquire("u1")).isFalse();
    }
}
