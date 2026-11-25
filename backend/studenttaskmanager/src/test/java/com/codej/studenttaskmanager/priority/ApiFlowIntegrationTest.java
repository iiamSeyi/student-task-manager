package com.codej.studenttaskmanager.priority;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codej.studenttaskmanager.task.Task;
import com.codej.studenttaskmanager.task.TaskRepository;
import com.codej.studenttaskmanager.user.User;
import com.codej.studenttaskmanager.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiFlowIntegrationTest {

    @Autowired MockMvc mvc;
    @MockitoBean UserRepository users;
    @MockitoBean TaskRepository tasks;

    private final Map<String, User> userStore = new HashMap<>();
    private final Map<String, Task> taskStore = new HashMap<>();

    @BeforeEach
    void wireInMemoryRepositories() {
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            if (u.getId() == null) {
                u.setId(UUID.randomUUID().toString());
            }
            userStore.put(u.getId(), u);
            return u;
        });
        when(users.existsByEmail(anyString())).thenAnswer(inv ->
                userStore.values().stream().anyMatch(u -> u.getEmail().equals(inv.getArgument(0))));
        when(users.findByEmail(anyString())).thenAnswer(inv ->
                userStore.values().stream().filter(u -> u.getEmail().equals(inv.getArgument(0))).findFirst());
        when(users.findById(anyString())).thenAnswer(inv ->
                Optional.ofNullable(userStore.get(inv.<String>getArgument(0))));

        when(tasks.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            if (t.getId() == null) {
                t.setId(UUID.randomUUID().toString());
            }
            Instant now = Instant.now();
            if (t.getCreatedAt() == null) {
                t.setCreatedAt(now);
            }
            t.setUpdatedAt(now);
            taskStore.put(t.getId(), t);
            return t;
        });
        when(tasks.findByIdAndOwnerId(anyString(), anyString())).thenAnswer(inv ->
                Optional.ofNullable(taskStore.get(inv.<String>getArgument(0)))
                        .filter(t -> t.getOwnerId().equals(inv.getArgument(1))));
        when(tasks.findByOwnerIdOrderByCreatedAtAsc(anyString())).thenAnswer(inv ->
                forOwner(inv.getArgument(0), false));
        when(tasks.findByOwnerIdAndCompletedFalse(anyString())).thenAnswer(inv ->
                forOwner(inv.getArgument(0), true));
    }

    private List<Task> forOwner(String ownerId, boolean openOnly) {
        List<Task> out = new ArrayList<>();
        for (Task t : taskStore.values()) {
            if (t.getOwnerId().equals(ownerId) && !(openOnly && t.isCompleted())) {
                out.add(t);
            }
        }
        return out;
    }

    private String registerAndLogin(String name, String email) throws Exception {
        String reg = "{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"password123\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(reg))
                .andExpect(status().isCreated());
        String login = "{\"email\":\"" + email + "\",\"password\":\"password123\"}";
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String createTask(String token, String json) throws Exception {
        String body = mvc.perform(post("/api/tasks").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void registerLoginCreatePrioritizeAndIsolateUsers() throws Exception {
        String ada = registerAndLogin("Ada", "ada@example.com");
        String lowId = createTask(ada, "{\"title\":\"later\",\"priority\":\"Low\"}");
        String highId = createTask(ada,
                "{\"title\":\"now\",\"priority\":\"High\",\"dueDate\":\"" + LocalDate.now() + "\"}");

        mvc.perform(get("/api/tasks/prioritized").header("Authorization", "Bearer " + ada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("rules"))
                .andExpect(jsonPath("$.tasks.length()").value(2))
                .andExpect(jsonPath("$.tasks[0].task.priority").value("High"))
                .andExpect(jsonPath("$.tasks[0].task.id").value(highId))
                .andExpect(jsonPath("$.tasks[1].task.id").value(lowId));

        String bob = registerAndLogin("Bob", "bob@example.com");
        mvc.perform(get("/api/tasks/" + highId).header("Authorization", "Bearer " + bob))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/tasks/prioritized").header("Authorization", "Bearer " + bob))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks.length()").value(0));
    }
}
