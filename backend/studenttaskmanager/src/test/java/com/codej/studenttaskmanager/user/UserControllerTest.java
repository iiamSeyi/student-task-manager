package com.codej.studenttaskmanager.user;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.codej.studenttaskmanager.common.GlobalExceptionHandler;
import com.codej.studenttaskmanager.config.JwtConfig;
import com.codej.studenttaskmanager.config.SecurityConfig;
import com.codej.studenttaskmanager.schedule.ScheduleRepository;
import com.codej.studenttaskmanager.task.TaskRepository;

@WebMvcTest(UserController.class)
@Import({UserService.class, SecurityConfig.class, JwtConfig.class, GlobalExceptionHandler.class})
class UserControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean UserRepository userRepository;
    @MockitoBean TaskRepository taskRepository;
    @MockitoBean ScheduleRepository scheduleRepository;

    @Test
    void meReturnsCurrentUser() throws Exception {
        User u = new User();
        u.setId("u1");
        u.setName("Ada");
        u.setEmail("a@b.com");
        when(userRepository.findById("u1")).thenReturn(Optional.of(u));
        mvc.perform(get("/api/users/me").with(jwt().jwt(j -> j.subject("u1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("u1"))
                .andExpect(jsonPath("$.email").value("a@b.com"));
    }

    @Test
    void noTokenIs401Json() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void garbageTokenIs401Json() throws Exception {
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer garbage"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void unknownUserIs401Json() throws Exception {
        when(userRepository.findById("ghost")).thenReturn(Optional.empty());
        mvc.perform(get("/api/users/me").with(jwt().jwt(j -> j.subject("ghost"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void listAllUsersEndpointIsGone() throws Exception {
        mvc.perform(get("/api/users").with(jwt().jwt(j -> j.subject("u1"))))
                .andExpect(status().isNotFound());
    }
}
