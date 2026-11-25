package com.codej.studenttaskmanager.schedule;

import java.time.LocalDate;
import java.util.List;

public record ScheduleDay(LocalDate date, String name, List<SessionView> sessions) {
}
