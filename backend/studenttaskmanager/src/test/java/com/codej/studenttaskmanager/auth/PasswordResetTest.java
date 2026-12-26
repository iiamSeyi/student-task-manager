package com.codej.studenttaskmanager.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.codej.studenttaskmanager.ai.AiUsageCounter;
import com.codej.studenttaskmanager.common.GlobalExceptionHandler;
import com.codej.studenttaskmanager.config.JwtConfig;
import com.codej.studenttaskmanager.config.MailProperties;
import com.codej.studenttaskmanager.config.SecurityConfig;
import com.codej.studenttaskmanager.reminder.EmailContent;
import com.codej.studenttaskmanager.reminder.EmailLimiter;
import com.codej.studenttaskmanager.reminder.EmailLinks;
import com.codej.studenttaskmanager.reminder.EmailLinks.Action;
import com.codej.studenttaskmanager.reminder.EmailSender;
import com.codej.studenttaskmanager.reminder.EmailTemplates;
import com.codej.studenttaskmanager.user.User;
import com.codej.studenttaskmanager.user.UserRepository;

@WebMvcTest(PasswordResetController.class)
@Import({PasswordResetService.class, EmailLimiter.class, EmailLinks.class, EmailTemplates.class,
        SecurityConfig.class, JwtConfig.class, GlobalExceptionHandler.class, PasswordResetTest.Config.class})
class PasswordResetTest {

    private static final Instant NOW = Instant.parse("2026-12-26T12:00:00Z");

    @TestConfiguration
    static class Config {
        @Bean
        TestClock clock() {
            return new TestClock();
        }

        @Bean
        MailProperties mailProperties() {
            return new MailProperties("u", "k", "s@example.test", "https://site.test", "job", 100);
        }
    }

    static class TestClock extends java.time.Clock {
        Instant now = NOW;

        @Override
        public java.time.ZoneId getZone() {
            return java.time.ZoneOffset.UTC;
        }

        @Override
        public java.time.Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Autowired MockMvc mvc;
    @Autowired TestClock clock;
    @Autowired EmailLinks links;
    @Autowired PasswordEncoder encoder;
    @MockitoBean UserRepository users;
    @MockitoBean EmailSender sender;
    @MockitoBean AiUsageCounter counter;

    private final Map<String, Long> counts = new HashMap<>();
    private User ada;

    @BeforeEach
    void setUp() {
        clock.now = NOW;
        counts.clear();
        ada = new User();
        ada.setId("u1");
        ada.setName("Ada");
        ada.setEmail("a@b.com");
        ada.setPasswordHash(encoder.encode("old-password"));
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(ada));
        when(users.findById("u1")).thenReturn(Optional.of(ada));
        when(sender.isEnabled()).thenReturn(true);
        when(sender.send(anyString(), any())).thenReturn(true);
        when(counter.increment(anyString(), any())).thenAnswer(i -> counts.merge(i.getArgument(0), 1L, Long::sum));
    }

    private ResultActions send(String path, String body) throws Exception {
        return mvc.perform(post("/api/auth/" + path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions forgot(String email) throws Exception {
        return send("forgot-password", "{\"email\":\"" + email + "\"}");
    }

    private ResultActions reset(String token, String password) throws Exception {
        return send("reset-password", "{\"token\":\"" + token + "\",\"newPassword\":\"" + password + "\"}");
    }

    private String emailedToken() throws Exception {
        forgot(" A@b.com ".trim()).andExpect(status().isNoContent());
        ArgumentCaptor<EmailContent> mail = ArgumentCaptor.forClass(EmailContent.class);
        verify(sender, atLeastOnce()).send(eq("a@b.com"), mail.capture());
        Matcher m = Pattern.compile("https://site\\.test/reset-password\\?token=(\\S+)")
                .matcher(mail.getValue().text());
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    @Test
    void emailedLinkSetsANewPasswordOnlyOnce() throws Exception {
        String token = emailedToken();
        reset(token, "new-password").andExpect(status().isNoContent());
        assertThat(encoder.matches("new-password", ada.getPasswordHash())).isTrue();
        reset(token, "third-password").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_link"));
        assertThat(encoder.matches("new-password", ada.getPasswordHash())).isTrue();
    }

    @Test
    void linkExpiresAfterAnHour() throws Exception {
        String token = emailedToken();
        clock.now = NOW.plus(Duration.ofHours(1));
        reset(token, "new-password").andExpect(status().isBadRequest());
        verify(users, never()).save(any());
    }

    @Test
    void unknownAddressLooksTheSameButSendsNothing() throws Exception {
        forgot("nobody@b.com").andExpect(status().isNoContent());
        verify(sender, never()).send(anyString(), any());
    }

    @Test
    void aFailedSendIsNotRevealed() throws Exception {
        when(sender.send(anyString(), any())).thenReturn(false);
        forgot("a@b.com").andExpect(status().isNoContent());
    }

    @Test
    void requestsAreLimitedPerAddressWhetherOrNotItExists() throws Exception {
        for (String email : new String[] {"a@b.com", "nobody@b.com"}) {
            for (int i = 0; i < 3; i++) {
                forgot(email).andExpect(status().isNoContent());
            }
            forgot(email).andExpect(status().isTooManyRequests());
        }
        assertThat(counts.keySet()).noneMatch(key -> key.contains("@"));
    }

    @Test
    void otherEmailLinksCannotResetAPassword() throws Exception {
        reset(links.create(Action.CONFIRM, "u1"), "new-password").andExpect(status().isBadRequest());
        reset(links.create(Action.UNSUBSCRIBE, "u1"), "new-password").andExpect(status().isBadRequest());
        reset(links.create(Action.RESET_PASSWORD, "u1"), "new-password").andExpect(status().isBadRequest());
        reset("nope", "new-password").andExpect(status().isBadRequest());
        verify(users, never()).save(any());
    }

    @Test
    void shortPasswordsAndBadAddressesAreRejected() throws Exception {
        reset(emailedToken(), "short").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"));
        forgot("nope").andExpect(status().isBadRequest());
    }

    @Test
    void saysSoWhenEmailIsNotSetUp() throws Exception {
        when(sender.isEnabled()).thenReturn(false);
        forgot("a@b.com").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("email_unavailable"));
    }
}
