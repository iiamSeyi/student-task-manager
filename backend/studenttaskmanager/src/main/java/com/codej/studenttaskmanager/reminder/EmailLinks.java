package com.codej.studenttaskmanager.reminder;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.codej.studenttaskmanager.config.JwtProperties;

/**
 * Signed links for emails, so nothing has to be stored per link. They share the JWT secret, but the
 * signed text starts with a prefix no JWT can have, so neither kind can be used as the other.
 */
@Component
public class EmailLinks {

    public enum Action {
        CONFIRM(Duration.ofHours(24)),
        UNSUBSCRIBE(Duration.ofDays(365)),
        RESET_PASSWORD(Duration.ofHours(1));

        private final Duration validity;

        Action(Duration validity) {
            this.validity = validity;
        }
    }

    public record Link(Action action, String subject) {
    }

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final SecretKeySpec key;
    private final Clock clock;

    public EmailLinks(JwtProperties jwt, Clock clock) {
        this.key = new SecretKeySpec(jwt.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.clock = clock;
    }

    public String create(Action action, String subject) {
        long expires = Instant.now(clock).plus(action.validity).getEpochSecond();
        String payload = ENCODER.encodeToString(
                (action + ":" + expires + ":" + subject).getBytes(StandardCharsets.UTF_8));
        return payload + "." + ENCODER.encodeToString(sign("email-link:v1:", payload));
    }

    /** Empty if the token is malformed, altered or expired. */
    public Optional<Link> read(String token) {
        String[] parts = token.split("\\.", -1);
        if (parts.length != 2) {
            return Optional.empty();
        }
        try {
            if (!MessageDigest.isEqual(sign("email-link:v1:", parts[0]), Base64.getUrlDecoder().decode(parts[1]))) {
                return Optional.empty();
            }
            String[] fields = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8)
                    .split(":", 3);
            if (Instant.now(clock).getEpochSecond() >= Long.parseLong(fields[1])) {
                return Optional.empty();
            }
            return Optional.of(new Link(Action.valueOf(fields[0]), fields[2]));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** A short keyed hash that reveals nothing about the value. */
    public String fingerprint(String value) {
        return ENCODER.encodeToString(sign("email-fingerprint:v1:", value)).substring(0, 22);
    }

    private byte[] sign(String purpose, String text) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return mac.doFinal((purpose + text).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
