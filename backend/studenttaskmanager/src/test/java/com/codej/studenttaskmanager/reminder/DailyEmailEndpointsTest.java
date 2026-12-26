package com.codej.studenttaskmanager.reminder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.codej.studenttaskmanager.ai.AiUsageCounter;
import com.codej.studenttaskmanager.common.GlobalExceptionHandler;
import com.codej.studenttaskmanager.config.JwtConfig;
import com.codej.studenttaskmanager.config.MailProperties;
import com.codej.studenttaskmanager.config.SecurityConfig;
import com.codej.studenttaskmanager.reminder.EmailLinks.Action;
import com.codej.studenttaskmanager.schedule.ScheduleRepository;
import com.codej.studenttaskmanager.task.TaskRepository;
import com.codej.studenttaskmanager.user.User;
import com.codej.studenttaskmanager.user.UserRepository;
import com.codej.studenttaskmanager.user.UserService;

@WebMvcTest(DailyEmailController.class)
@Import({DailyEmailService.class, EmailLimiter.class, EmailLinks.class, EmailTemplates.class, UserService.class,
        SecurityConfig.class, JwtConfig.class, GlobalExceptionHandler.class, DailyEmailEndpointsTest.Config.class})
class DailyEmailEndpointsTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 26);

    @TestConfiguration
    static class Config {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-26T12:00:00Z"), ZoneOffset.UTC);
        }

        @Bean
        MailProperties mailProperties() {
            return new MailProperties("u", "k", "s@example.test", "https://site.test", "job-secret", 100);
        }
    }

    @Autowired MockMvc mvc;
    @Autowired EmailLinks links;
    @MockitoBean UserRepository users;
    @MockitoBean TaskRepository tasks;
    @MockitoBean ScheduleRepository schedules;
    @MockitoBean EmailSender sender;
    @MockitoBean AiUsageCounter counter;

    private final Map<String, Long> counts = new HashMap<>();
    private User ada;

    @BeforeEach
    void setUp() {
        counts.clear();
        ada = user("u1", "a@b.com");
        when(users.findById("u1")).thenReturn(Optional.of(ada));
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(users.claimDigest(anyString(), anyString())).thenReturn(1L);
        when(sender.isEnabled()).thenReturn(true);
        when(sender.send(anyString(), any())).thenReturn(true);
        when(counter.increment(anyString(), any())).thenAnswer(i -> counts.merge(i.getArgument(0), 1L, Long::sum));
    }

    private static User user(String id, String email) {
        User user = new User();
        user.setId(id);
        user.setName("Ada <b>");
        user.setEmail(email);
        return user;
    }

    private ResultActions as(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(jwt().jwt(j -> j.subject("u1"))));
    }

    private ResultActions useLink(String token) throws Exception {
        return mvc.perform(post("/api/email-links").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\"}"));
    }

    private ResultActions runJob(String secret) throws Exception {
        return mvc.perform(post("/api/jobs/daily-email").header("X-Job-Secret", secret));
    }

    @Test
    void turningOnOnlySendsAConfirmationWithoutUserText() throws Exception {
        as(post("/api/users/me/daily-email")).andExpect(status().isNoContent());
        ArgumentCaptor<EmailContent> mail = ArgumentCaptor.forClass(EmailContent.class);
        verify(sender).send(eq("a@b.com"), mail.capture());
        assertThat(mail.getValue().html()).contains("https://site.test/email?token=").doesNotContain("Ada");
        assertThat(ada.isDailyEmail()).isFalse();
    }

    @Test
    void confirmationsAreLimitedPerUserPerDay() throws Exception {
        for (int i = 0; i < EmailLimiter.CONFIRMATIONS_PER_USER; i++) {
            as(post("/api/users/me/daily-email")).andExpect(status().isNoContent());
        }
        as(post("/api/users/me/daily-email")).andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error").value("too_many_requests"));
        verify(sender, times(EmailLimiter.CONFIRMATIONS_PER_USER)).send(anyString(), any());
    }

    @Test
    void nothingIsSentWhenTheCounterIsDownOrEmailIsOff() throws Exception {
        when(counter.increment(anyString(), any())).thenThrow(new DataAccessResourceFailureException("down"));
        as(post("/api/users/me/daily-email")).andExpect(status().isTooManyRequests());
        when(sender.isEnabled()).thenReturn(false);
        as(post("/api/users/me/daily-email")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("email_unavailable"));
        verify(sender, never()).send(anyString(), any());
    }

    @Test
    void linksTurnTheEmailOnAndOffWithoutALogin() throws Exception {
        useLink(links.create(Action.CONFIRM, "u1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyEmail").value(true));
        assertThat(ada.isDailyEmail()).isTrue();
        useLink(links.create(Action.UNSUBSCRIBE, "u1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyEmail").value(false));
        assertThat(ada.isDailyEmail()).isFalse();
    }

    @Test
    void badLinksAndLinksForDeletedAccountsAreRejected() throws Exception {
        useLink("nope").andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_link"));
        useLink(links.create(Action.CONFIRM, "gone")).andExpect(status().isBadRequest());
        useLink(links.create(Action.RESET_PASSWORD, "u1")).andExpect(status().isBadRequest());
        useLink("").andExpect(status().isBadRequest());
        verify(users, never()).save(any());
    }

    @Test
    void anEmailLinkIsNotALogin() throws Exception {
        mvc.perform(post("/api/users/me/daily-email")
                .header("Authorization", "Bearer " + links.create(Action.CONFIRM, "u1")))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/users/me/daily-email")).andExpect(status().isUnauthorized());
    }

    @Test
    void turningOffInSettingsTakesEffectAtOnce() throws Exception {
        ada.setDailyEmail(true);
        as(delete("/api/users/me/daily-email")).andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyEmail").value(false));
    }

    @Test
    void jobNeedsTheSecret() throws Exception {
        runJob("wrong").andExpect(status().isUnauthorized());
        mvc.perform(post("/api/jobs/daily-email")).andExpect(status().isUnauthorized());
        as(post("/api/jobs/daily-email")).andExpect(status().isUnauthorized());
        verify(users, never()).findByDailyEmailTrue();
    }

    @Test
    void jobSkipsPeopleWithNothingDueOrAlreadyEmailed() throws Exception {
        User done = user("u2", "done@b.com");
        done.setLastDigestDay(TODAY.toString());
        User raced = user("u3", "raced@b.com");
        User idle = user("u4", "idle@b.com");
        when(users.findByDailyEmailTrue()).thenReturn(List.of(ada, done, raced, idle));
        when(users.claimDigest("u3", TODAY.toString())).thenReturn(0L);
        when(tasks.findByOwnerIdAndCompletedFalse(anyString())).thenReturn(List.of(DigestTest.task("t", TODAY)));
        when(tasks.findByOwnerIdAndCompletedFalse("u4")).thenReturn(List.of());
        runJob("job-secret").andExpect(status().isOk()).andExpect(jsonPath("$.sent").value(1))
                .andExpect(jsonPath("$.nothingDue").value(1)).andExpect(jsonPath("$.failed").value(0));
        verify(sender).send(eq("a@b.com"), any());
        verify(sender, times(1)).send(anyString(), any());
    }

    @Test
    void oneFailedEmailIsReleasedForRetryAndOthersStillGo() throws Exception {
        when(users.findByDailyEmailTrue()).thenReturn(List.of(ada, user("u2", "b@b.com")));
        when(tasks.findByOwnerIdAndCompletedFalse(anyString())).thenReturn(List.of(DigestTest.task("t", TODAY)));
        when(sender.send(eq("a@b.com"), any())).thenReturn(false);
        runJob("job-secret").andExpect(status().isBadGateway()).andExpect(jsonPath("$.sent").value(1))
                .andExpect(jsonPath("$.failed").value(1));
        verify(users).releaseDigest("u1");
        verify(users, never()).releaseDigest("u2");
    }
}
