package com.codej.studenttaskmanager.schedule;

public record SessionView(String taskId, String title, String time, int durationMinutes, SessionType type) {
}
