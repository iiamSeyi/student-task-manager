package com.codej.studenttaskmanager.priority;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record AiRanking(
        @JsonPropertyDescription("The id of the task, copied exactly from the input") String taskId,
        @JsonPropertyDescription("1-based position; 1 is the most urgent task") int rank,
        @JsonPropertyDescription("Why the task has this rank, at most 20 words, addressed to the student") String reason) {
}
