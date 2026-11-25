package com.codej.studenttaskmanager.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import com.codej.studenttaskmanager.config.JwtConfig;
import com.codej.studenttaskmanager.config.JwtProperties;
import com.codej.studenttaskmanager.user.User;

class JwtServiceTest {

    @Test
    void issuedTokenDecodesWithSubjectAndExpiry() {
        JwtProperties props = new JwtProperties("test-secret-test-secret-test-secret-123", Duration.ofHours(1));
        JwtConfig config = new JwtConfig();
        Clock clock = Clock.fixed(Instant.now(), ZoneOffset.UTC);
        JwtService service = new JwtService(config.jwtEncoder(props), props, clock);
        User u = new User();
        u.setId("u1");

        Jwt jwt = config.jwtDecoder(props).decode(service.issue(u));

        assertThat(jwt.getSubject()).isEqualTo("u1");
        assertThat(jwt.getHeaders().get("alg")).isEqualTo("HS256");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(1));
    }
}
