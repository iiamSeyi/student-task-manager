package com.codej.studenttaskmanager.priority;

import com.codej.studenttaskmanager.ai.AiCallLimiter;
import com.codej.studenttaskmanager.task.Task;
import com.codej.studenttaskmanager.task.TaskService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;

@Service
public class PrioritizationService {

    public static final int AI_MAX_TASKS = 50;

    private final TaskService taskService;
    private final RuleBasedScorer scorer;
    private final AiPrioritizer ai;
    private final RankingCache cache;
    private final AiCallLimiter limiter;
    private final Clock clock;

    public PrioritizationService(TaskService taskService, RuleBasedScorer scorer, AiPrioritizer ai,
            RankingCache cache, AiCallLimiter limiter, Clock clock) {
        this.taskService = taskService;
        this.scorer = scorer;
        this.ai = ai;
        this.cache = cache;
        this.limiter = limiter;
        this.clock = clock;
    }

    public PrioritizedResponse prioritize(String userId) {
        List<Task> tasks = taskService.openTasks(userId);
        if (tasks.isEmpty()) {
            return new PrioritizedResponse(RankingSource.RULES, Instant.now(clock), List.of());
        }
        LocalDate today = LocalDate.now(clock);
        List<ScoredTask> baseline = scorer.rank(tasks);
        if (baseline.size() > AI_MAX_TASKS) {
            return rules(baseline);
        }
        String key = RankingCache.key(userId, today, tasks);
        Optional<PrioritizedResponse> cached = cache.get(key);
        if (cached.isPresent()) {
            return cached.get();
        }
        Optional<List<AiRanking>> aiResult = limiter.tryAcquire(userId)
                ? ai.rerank(baseline, today) : Optional.empty();
        if (aiResult.isEmpty()) {
            return rules(baseline);
        }
        PrioritizedResponse response = merge(baseline, aiResult.get());
        cache.put(key, response);
        return response;
    }

    private PrioritizedResponse rules(List<ScoredTask> baseline) {
        List<RankedTask> ranked = IntStream.range(0, baseline.size())
                .mapToObj(i -> {
                    ScoredTask s = baseline.get(i);
                    return new RankedTask(s.task(), i + 1, s.score(), s.reason());
                })
                .toList();
        return new PrioritizedResponse(RankingSource.RULES, Instant.now(clock), ranked);
    }

    private PrioritizedResponse merge(List<ScoredTask> baseline, List<AiRanking> rankings) {
        Map<String, ScoredTask> byId = baseline.stream()
                .collect(Collectors.toMap(s -> s.task().getId(), Function.identity()));
        List<RankedTask> ranked = IntStream.range(0, rankings.size())
                .mapToObj(i -> {
                    AiRanking r = rankings.get(i);
                    ScoredTask s = byId.get(r.taskId());
                    return new RankedTask(s.task(), i + 1, s.score(), r.reason());
                })
                .toList();
        return new PrioritizedResponse(RankingSource.AI, Instant.now(clock), ranked);
    }
}
