package com.codej.studenttaskmanager.priority;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codej.studenttaskmanager.common.GlobalExceptionHandler;
import com.codej.studenttaskmanager.config.JwtConfig;
import com.codej.studenttaskmanager.config.SecurityConfig;
import com.codej.studenttaskmanager.task.Priority;
import com.codej.studenttaskmanager.task.Task;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PrioritizationController.class)
@Import({SecurityConfig.class, JwtConfig.class, GlobalExceptionHandler.class})
class PrioritizationControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean PrioritizationService service;

    @Test
    void returnsRankedTasksWithLowercaseSource() throws Exception {
        Task t = Task.builder().id("t1").ownerId("u1").title("x").priority(Priority.HIGH).build();
        when(service.prioritize("u1")).thenReturn(new PrioritizedResponse(RankingSource.AI,
                Instant.parse("2026-11-24T12:00:00Z"), List.of(new RankedTask(t, 1, 88.5, "why"))));

        mvc.perform(get("/api/tasks/prioritized").with(jwt().jwt(j -> j.subject("u1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("ai"))
                .andExpect(jsonPath("$.tasks[0].rank").value(1))
                .andExpect(jsonPath("$.tasks[0].task.title").value("x"))
                .andExpect(jsonPath("$.tasks[0].reason").value("why"));
    }

    @Test
    void withoutTokenIs401() throws Exception {
        mvc.perform(get("/api/tasks/prioritized")).andExpect(status().isUnauthorized());
    }
}
