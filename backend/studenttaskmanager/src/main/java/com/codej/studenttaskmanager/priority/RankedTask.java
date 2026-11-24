package com.codej.studenttaskmanager.priority;

import com.codej.studenttaskmanager.task.Task;

public record RankedTask(Task task, int rank, double score, String reason) {
}
