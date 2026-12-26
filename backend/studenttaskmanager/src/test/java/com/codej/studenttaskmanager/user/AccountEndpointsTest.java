package com.codej.studenttaskmanager.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.codej.studenttaskmanager.common.GlobalExceptionHandler;
import com.codej.studenttaskmanager.config.JwtConfig;
import com.codej.studenttaskmanager.config.SecurityConfig;
import com.codej.studenttaskmanager.schedule.ScheduleRepository;
import com.codej.studenttaskmanager.task.TaskRepository;

@WebMvcTest(UserController.class)
@Import({UserService.class, SecurityConfig.class, JwtConfig.class, GlobalExceptionHandler.class})
class AccountEndpointsTest {

    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder encoder;
    @MockitoBean UserRepository users;
    @MockitoBean TaskRepository tasks;
    @MockitoBean ScheduleRepository schedules;

    private User ada;

    @BeforeEach
    void setUp() {
        ada = new User();
        ada.setId("u1");
        ada.setName("Ada");
        ada.setEmail("a@b.com");
        ada.setPasswordHash(encoder.encode("old-password"));
        when(users.findById("u1")).thenReturn(Optional.of(ada));
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.with(jwt().jwt(j -> j.subject("u1")))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void nameIsTrimmedAndSaved() throws Exception {
        send(put("/api/users/me"), "{\"name\":\"  Ada L \"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Ada L"));
        verify(users).save(ada);
    }

    @Test
    void blankNameIsRejected() throws Exception {
        send(put("/api/users/me"), "{\"name\":\"  \"}").andExpect(status().isBadRequest());
        verify(users, never()).save(any());
    }

    @Test
    void coursesAreTrimmedAndDuplicatesDroppedIgnoringCase() throws Exception {
        send(put("/api/users/me/courses"), "{\"courses\":[\" BIOL 101 \",\"biol 101\",\"HIST 200\"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courses.length()").value(2))
                .andExpect(jsonPath("$.courses[0]").value("BIOL 101"))
                .andExpect(jsonPath("$.courses[1]").value("HIST 200"));
    }

    @Test
    void invalidCourseListsAreRejected() throws Exception {
        String tooMany = IntStream.range(0, 31).mapToObj(i -> "\"C" + i + "\"").collect(Collectors.joining(","));
        send(put("/api/users/me/courses"), "{\"courses\":[" + tooMany + "]}").andExpect(status().isBadRequest());
        send(put("/api/users/me/courses"), "{\"courses\":[\" \"]}").andExpect(status().isBadRequest());
        send(put("/api/users/me/courses"), "{\"courses\":[\"" + "x".repeat(51) + "\"]}")
                .andExpect(status().isBadRequest());
        send(put("/api/users/me/courses"), "{}").andExpect(status().isBadRequest());
        verify(users, never()).save(any());
    }

    @Test
    void passwordChangesWithTheCurrentPassword() throws Exception {
        send(put("/api/users/me/password"),
                "{\"currentPassword\":\"old-password\",\"newPassword\":\"new-password\"}")
                .andExpect(status().isNoContent());
        assertThat(encoder.matches("new-password", ada.getPasswordHash())).isTrue();
    }

    @Test
    void wrongCurrentPasswordIs400SoTheSessionIsNotEnded() throws Exception {
        send(put("/api/users/me/password"), "{\"currentPassword\":\"nope\",\"newPassword\":\"new-password\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_password"));
        verify(users, never()).save(any());
    }

    @Test
    void newPasswordFollowsTheRegistrationRules() throws Exception {
        send(put("/api/users/me/password"), "{\"currentPassword\":\"old-password\",\"newPassword\":\"short\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.newPassword").exists());
        send(put("/api/users/me/password"),
                "{\"currentPassword\":\"old-password\",\"newPassword\":\"" + "x".repeat(73) + "\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteRemovesTheUsersDataThenTheUser() throws Exception {
        send(post("/api/users/me/delete"), "{\"password\":\"old-password\"}").andExpect(status().isNoContent());
        InOrder order = inOrder(tasks, schedules, users);
        order.verify(tasks).deleteByOwnerId("u1");
        order.verify(schedules).deleteByUserId("u1");
        order.verify(users).deleteById("u1");
    }

    @Test
    void deleteWithAWrongPasswordRemovesNothing() throws Exception {
        send(post("/api/users/me/delete"), "{\"password\":\"nope\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("invalid_password"));
        verify(tasks, never()).deleteByOwnerId(anyString());
        verify(schedules, never()).deleteByUserId(anyString());
        verify(users, never()).deleteById(anyString());
    }

    @Test
    void accountEndpointsNeedALogin() throws Exception {
        mvc.perform(post("/api/users/me/delete").contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"old-password\"}")).andExpect(status().isUnauthorized());
    }
}
