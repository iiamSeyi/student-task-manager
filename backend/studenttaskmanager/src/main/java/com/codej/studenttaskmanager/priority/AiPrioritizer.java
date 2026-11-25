package com.codej.studenttaskmanager.priority;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AiPrioritizer {

    /** Re-ranks the formula-scored tasks; empty when AI is unavailable or its output is unusable. */
    Optional<List<AiRanking>> rerank(List<ScoredTask> baseline, LocalDate today);
}
