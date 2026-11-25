package com.codej.studenttaskmanager.schedule;

/** One session as returned by the model; all fields are unvalidated text/numbers. */
public record AiSession(String date, String taskId, String time, int durationMinutes, String type) {
}
