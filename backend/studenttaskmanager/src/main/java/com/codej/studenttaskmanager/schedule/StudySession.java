package com.codej.studenttaskmanager.schedule;

import java.time.LocalDate;

/** One scheduled block; {@code time} is "HH:mm". */
public record StudySession(
        String taskId, String title, LocalDate date, String time, int durationMinutes, SessionType type) {
}
