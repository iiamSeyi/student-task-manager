package com.codej.studenttaskmanager.schedule;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codej.studenttaskmanager.common.GlobalExceptionHandler;
import com.codej.studenttaskmanager.common.NotFoundException;
import com.codej.studenttaskmanager.config.JwtConfig;
import com.codej.studenttaskmanager.config.SecurityConfig;
import com.codej.studenttaskmanager.priority.RankingSource;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ScheduleController.class)
@Import({SecurityConfig.class, JwtConfig.class, GlobalExceptionHandler.class})
class ScheduleControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean ScheduleService service;

    static ScheduleResponse response() {
        return new ScheduleResponse(RankingSource.RULES, Instant.parse("2026-11-24T12:00:00Z"), false,
                List.of(new ScheduleDay(LocalDate.of(2026, 11, 24), "Tuesday",
                        List.of(new SessionView("a", "A", "09:00", 60, SessionType.STUDY)))));
    }

    @Test
    void generateWithoutBodyUsesTwoHours() throws Exception {
        when(service.generate("u1", 2)).thenReturn(response());

        mvc.perform(post("/api/schedule/generate").with(jwt().jwt(j -> j.subject("u1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("rules"))
                .andExpect(jsonPath("$.stale").value(false))
                .andExpect(jsonPath("$.days[0].date").value("2026-11-24"))
                .andExpect(jsonPath("$.days[0].name").value("Tuesday"))
                .andExpect(jsonPath("$.days[0].sessions[0].time").value("09:00"))
                .andExpect(jsonPath("$.days[0].sessions[0].type").value("Study"));
        verify(service).generate("u1", 2);
    }

    @Test
    void generateUsesProvidedHours() throws Exception {
        when(service.generate("u1", 4)).thenReturn(response());

        mvc.perform(post("/api/schedule/generate").with(jwt().jwt(j -> j.subject("u1")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"hoursPerDay\":4}"))
                .andExpect(status().isOk());
        verify(service).generate("u1", 4);
    }

    @Test
    void generateRejectsTooManyHours() throws Exception {
        mvc.perform(post("/api/schedule/generate").with(jwt().jwt(j -> j.subject("u1")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"hoursPerDay\":9}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"));
    }

    @Test
    void generateRejectsZeroHours() throws Exception {
        mvc.perform(post("/api/schedule/generate").with(jwt().jwt(j -> j.subject("u1")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"hoursPerDay\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getWithNoneSavedIs404() throws Exception {
        when(service.latest("u1")).thenThrow(new NotFoundException("No schedule"));

        mvc.perform(get("/api/schedule").with(jwt().jwt(j -> j.subject("u1"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("not_found"));
    }

    @Test
    void withoutTokenIs401() throws Exception {
        mvc.perform(get("/api/schedule")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/schedule/generate")).andExpect(status().isUnauthorized());
    }
}
