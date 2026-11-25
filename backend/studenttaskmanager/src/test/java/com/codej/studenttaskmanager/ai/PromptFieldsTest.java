package com.codej.studenttaskmanager.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.codej.studenttaskmanager.task.Priority;
import com.codej.studenttaskmanager.task.Task;

class PromptFieldsTest {

    private static Task.TaskBuilder task() {
        return Task.builder().id("a").ownerId("secret-owner").title("T").course("C")
                .dueDate(LocalDate.of(2026, 12, 1)).priority(Priority.HIGH);
    }

    @Test
    void containsExactlySixKeysAndNoOwner() {
        Map<String, Object> m = PromptFields.baseTask(task().description("d").build());

        assertThat(m).containsOnlyKeys("id", "title", "course", "description", "dueDate", "priority");
        assertThat(m).containsEntry("dueDate", "2026-12-01").containsEntry("priority", "High");
        assertThat(m.values()).doesNotContain("secret-owner");
    }

    @Test
    void truncatesDescriptionAt300() {
        assertThat((String) PromptFields.baseTask(task().description("x".repeat(500)).build()).get("description"))
                .hasSize(300);
        assertThat((String) PromptFields.baseTask(task().description("x".repeat(300)).build()).get("description"))
                .hasSize(300);
    }

    @Test
    void nullsStayNull() {
        Map<String, Object> m = PromptFields.baseTask(Task.builder().id("a").build());

        assertThat(m.get("description")).isNull();
        assertThat(m.get("dueDate")).isNull();
        assertThat(m.get("priority")).isNull();
    }
}
