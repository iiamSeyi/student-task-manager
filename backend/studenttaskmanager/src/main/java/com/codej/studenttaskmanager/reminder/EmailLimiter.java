package com.codej.studenttaskmanager.reminder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import com.codej.studenttaskmanager.ai.AiUsageCounter;
import com.codej.studenttaskmanager.config.MailProperties;

/** Daily email caps, counted in the same store as the AI limits. An unreachable store denies the email. */
@Component
public class EmailLimiter {

    static final int CONFIRMATIONS_PER_USER = 3;
    static final int CONFIRMATIONS_TOTAL = 50;
    static final int RESETS_PER_ADDRESS = 3;
    static final int RESETS_TOTAL = 50;

    private static final Logger log = LoggerFactory.getLogger(EmailLimiter.class);

    private final AiUsageCounter counter;
    private final MailProperties props;
    private final Clock clock;

    public EmailLimiter(AiUsageCounter counter, MailProperties props, Clock clock) {
        this.counter = counter;
        this.props = props;
        this.clock = clock;
    }

    /** Anyone can sign up with any address, so confirmations have much lower caps than digests. */
    public boolean allowConfirmation(String userId) {
        return allow("confirm:user:" + userId, CONFIRMATIONS_PER_USER)
                && allow("confirm:total", CONFIRMATIONS_TOTAL)
                && allowEmail();
    }

    /** Takes a fingerprint rather than the address, so addresses are not stored in the counter. */
    public boolean allowResetRequest(String addressFingerprint) {
        return allow("reset:address:" + addressFingerprint, RESETS_PER_ADDRESS);
    }

    public boolean allowResetEmail() {
        return allow("reset:total", RESETS_TOTAL) && allowEmail();
    }

    public boolean allowEmail() {
        return allow("total", props.dailyLimitTotal());
    }

    private boolean allow(String key, int limit) {
        try {
            Instant expiresAt = Instant.now(clock).plus(Duration.ofDays(2));
            return counter.increment(LocalDate.now(clock) + ":mail:" + key, expiresAt) <= limit;
        } catch (DataAccessException e) {
            log.warn("Email skipped: usage counter unavailable ({})", e.getClass().getSimpleName());
            return false;
        }
    }
}
