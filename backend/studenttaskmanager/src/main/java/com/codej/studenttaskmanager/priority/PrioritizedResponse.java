package com.codej.studenttaskmanager.priority;

import java.time.Instant;
import java.util.List;

public record PrioritizedResponse(RankingSource source, Instant generatedAt, List<RankedTask> tasks) {
}
