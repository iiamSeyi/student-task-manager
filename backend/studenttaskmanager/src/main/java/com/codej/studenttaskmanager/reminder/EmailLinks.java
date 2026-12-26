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
        UNSUBSCRIBE(Duration.ofDays(365));

        private final Duration validity;

        Action(Duration validity) {
            this.validity = validity;
        }
    }

    public record Link(Action action, String userId) {
    }

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final SecretKeySpec key;
    private final Clock clock;

    public EmailLinks(JwtProperties jwt, Clock clock) {
        this.key = new SecretKeySpec(jwt.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.clock = clock;
    }

    public String create(Action action, String userId) {
        long expires = Instant.now(clock).plus(action.validity).getEpochSecond();
        String payload = ENCODER.encodeToString(
                (action + ":" + expires + ":" + userId).getBytes(StandardCharsets.UTF_8));
        return payload + "." + ENCODER.encodeToString(sign(payload));
    }

    /** Empty if the token is malformed, altered or expired. */
    public Optional<Link> read(String token) {
        String[] parts = token.split("\\.", -1);
        if (parts.length != 2) {
            return Optional.empty();
        }
        try {
            if (!MessageDigest.isEqual(sign(parts[0]), Base64.getUrlDecoder().decode(parts[1]))) {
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

    private byte[] sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return mac.doFinal(("email-link:v1:" + payload).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
