package com.codej.studenttaskmanager.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

class PriorityJsonTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void highRoundTrips() {
        assertThat(mapper.readValue("\"High\"", Priority.class)).isEqualTo(Priority.HIGH);
        assertThat(mapper.writeValueAsString(Priority.HIGH)).isEqualTo("\"High\"");
    }

    @Test
    void lowercaseDeserializes() {
        assertThat(mapper.readValue("\"high\"", Priority.class)).isEqualTo(Priority.HIGH);
    }

    @Test
    void unknownValueThrows() {
        assertThatThrownBy(() -> mapper.readValue("\"Urgent\"", Priority.class))
                .isInstanceOf(Exception.class);
    }

    @Test
    void taskSerializesIsSharedAndHidesOwner() {
        Task t = Task.builder().id("t1").ownerId("u1").title("x").isShared(true).build();
        String json = mapper.writeValueAsString(t);
        assertThat(json).contains("\"isShared\":true").doesNotContain("ownerId").doesNotContain("\"shared\"");
        assertThat(mapper.readValue(json, Task.class).isShared()).isTrue();
    }
}
