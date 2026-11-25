package com.codej.studenttaskmanager.task;

import java.time.Instant;
import java.time.LocalDate;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("tasks")
public class Task {

    @Id
    private String id;

    @Indexed
    @JsonIgnore
    private String ownerId;

    private String title;
    private String description;
    private String course;
    private LocalDate dueDate;
    private Priority priority;

    private boolean hasReminder;
    private String reminderChannel;

    // Lombok derives the "shared" accessors; hide them so only "isShared" is serialized.
    @JsonProperty("isShared")
    @Getter(onMethod_ = @JsonIgnore)
    @Setter(onMethod_ = @JsonIgnore)
    private boolean isShared;

    private boolean completed;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
