package com.codej.studenttaskmanager.task;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TaskRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 2000) String description,
        @Size(max = 100) String course,
        LocalDate dueDate,
        @NotNull Priority priority,
        Boolean hasReminder,
        String reminderChannel,
        @JsonProperty("isShared") Boolean isShared,
        Boolean completed) {
}
