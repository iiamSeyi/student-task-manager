package com.codej.studenttaskmanager.ai;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import com.codej.studenttaskmanager.config.AiProperties;

/** Caps paid AI calls per user and overall per day; callers fall back to rules when denied. */
@Component
public class AiCallLimiter {

    private static final Logger log = LoggerFactory.getLogger(AiCallLimiter.class);

    private final AiUsageCounter counter;
    private final ClaudeGateway gateway;
    private final AiProperties props;
    private final Clock clock;

    public AiCallLimiter(AiUsageCounter counter, ClaudeGateway gateway, AiProperties props, Clock clock) {
        this.counter = counter;
        this.gateway = gateway;
        this.props = props;
        this.clock = clock;
    }

    /** Reserves one AI call. Failed calls count too, and an unreachable counter denies the call. */
    public boolean tryAcquire(String userId) {
        if (!gateway.isEnabled()) {
            return false;
        }
        String day = LocalDate.now(clock).toString();
        Instant expiresAt = Instant.now(clock).plus(Duration.ofDays(2));
        try {
            // User first, so someone over their own limit cannot use up everyone's total.
            if (counter.increment(day + ":user:" + userId, expiresAt) > props.dailyLimitPerUser()) {
                log.warn("AI call skipped: daily limit per user reached");
                return false;
            }
            if (counter.increment(day + ":total", expiresAt) > props.dailyLimitTotal()) {
                log.warn("AI call skipped: total daily limit reached");
                return false;
            }
            return true;
        } catch (DataAccessException e) {
            log.warn("AI call skipped: usage counter unavailable ({})", e.getClass().getSimpleName());
            return false;
        }
    }
}
