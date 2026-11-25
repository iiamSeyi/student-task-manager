package com.codej.studenttaskmanager.schedule;

import com.codej.studenttaskmanager.priority.RankingSource;
import java.time.Instant;
import java.util.List;

public record ScheduleResponse(RankingSource source, Instant generatedAt, boolean stale, List<ScheduleDay> days) {
}
