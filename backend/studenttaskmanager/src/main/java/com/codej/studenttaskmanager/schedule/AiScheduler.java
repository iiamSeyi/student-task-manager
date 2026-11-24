package com.codej.studenttaskmanager.schedule;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.codej.studenttaskmanager.priority.RankedTask;

public interface AiScheduler {

    /** Validated AI schedule for the 7 days from {@code start}, or empty when unavailable or rejected. */
    Optional<List<StudySession>> plan(List<RankedTask> ranked, LocalDate start, int hoursPerDay);
}
