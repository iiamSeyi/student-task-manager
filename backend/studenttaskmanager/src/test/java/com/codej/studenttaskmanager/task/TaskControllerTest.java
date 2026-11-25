package com.codej.studenttaskmanager.task;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.codej.studenttaskmanager.common.GlobalExceptionHandler;
import com.codej.studenttaskmanager.common.NotFoundException;
import com.codej.studenttaskmanager.config.JwtConfig;
import com.codej.studenttaskmanager.config.SecurityConfig;

@WebMvcTest(TaskController.class)
@Import({SecurityConfig.class, JwtConfig.class, GlobalExceptionHandler.class})
class TaskControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean TaskService service;

    private MockHttpServletRequestBuilder postTask(String body) {
        return post("/api/tasks").with(jwt().jwt(j -> j.subject("u1")))
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    void postValidReturns201() throws Exception {
        Task t = Task.builder().id("t1").ownerId("u1").title("x").priority(Priority.HIGH).build();
        when(service.create(eq("u1"), any(TaskRequest.class))).thenReturn(t);
        mvc.perform(postTask("{\"title\":\"x\",\"priority\":\"High\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority").value("High"));
    }

    @Test
    void unknownPriorityIs400() throws Exception {
        mvc.perform(postTask("{\"title\":\"x\",\"priority\":\"Urgent\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"));
    }

    @Test
    void badDateIs400() throws Exception {
        mvc.perform(postTask("{\"title\":\"x\",\"priority\":\"Low\",\"dueDate\":\"2026-13-45\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"));
    }

    @Test
    void missingTitleIs400WithField() throws Exception {
        mvc.perform(postTask("{\"priority\":\"Low\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.title").exists());
    }

    @Test
    void unknownTaskIs404() throws Exception {
        when(service.get("u1", "t9")).thenThrow(new NotFoundException("Task not found"));
        mvc.perform(get("/api/tasks/t9").with(jwt().jwt(j -> j.subject("u1"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("not_found"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/tasks/t1").with(jwt().jwt(j -> j.subject("u1"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void noTokenIs401() throws Exception {
        mvc.perform(get("/api/tasks")).andExpect(status().isUnauthorized());
    }
}
