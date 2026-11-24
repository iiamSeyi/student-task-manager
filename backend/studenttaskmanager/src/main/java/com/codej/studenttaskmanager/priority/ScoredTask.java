package com.codej.studenttaskmanager.priority;

import com.codej.studenttaskmanager.task.Task;

public record ScoredTask(Task task, double score, String reason) {
}
