package com.codej.studenttaskmanager.priority;

import static com.codej.studenttaskmanager.task.Priority.HIGH;
import static com.codej.studenttaskmanager.task.Priority.LOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codej.studenttaskmanager.ai.AiCallLimiter;
import com.codej.studenttaskmanager.task.Priority;
import com.codej.studenttaskmanager.task.Task;
import com.codej.studenttaskmanager.task.TaskService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PrioritizationServiceTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-11-24T12:00:00Z"));
    private final LocalDate today = LocalDate.of(2026, 11, 24);
    private final Instant created = Instant.parse("2026-11-20T10:00:00Z");

    private TaskService taskService;
    private AiPrioritizer ai;
    private AiCallLimiter limiter;
    private RuleBasedScorer scorer;
    private PrioritizationService service;

    @BeforeEach
    void setUp() {
        taskService = mock(TaskService.class);
        ai = mock(AiPrioritizer.class);
        limiter = mock(AiCallLimiter.class);
        when(limiter.tryAcquire(anyString())).thenReturn(true);
        scorer = new RuleBasedScorer(clock);
        service = new PrioritizationService(taskService, scorer, ai, new RankingCache(), limiter, clock);
    }

    private Task task(String id, Priority p, LocalDate due, Instant updated) {
        return Task.builder().id(id).title(id).priority(p).dueDate(due)
                .createdAt(created).updatedAt(updated).build();
    }

    private List<Task> twoTasks() {
        return List.of(task("hi", HIGH, today, created), task("lo", LOW, null, created));
    }

    private List<AiRanking> aiOrder() {
        return List.of(new AiRanking("lo", 1, "ai reason lo"), new AiRanking("hi", 2, "ai reason hi"));
    }

    @Test
    void aiSuccessUsesAiOrderAndReasonsWithFormulaScores() {
        List<Task> tasks = twoTasks();
        when(taskService.openTasks("u1")).thenReturn(tasks);
        when(ai.rerank(any(), any())).thenReturn(Optional.of(aiOrder()));

        PrioritizedResponse r = service.prioritize("u1");

        assertThat(r.source()).isEqualTo(RankingSource.AI);
        assertThat(r.generatedAt()).isEqualTo(clock.instant());
        assertThat(r.tasks()).extracting(t -> t.task().getId()).containsExactly("lo", "hi");
        assertThat(r.tasks()).extracting(RankedTask::rank).containsExactly(1, 2);
        assertThat(r.tasks()).extracting(RankedTask::reason).containsExactly("ai reason lo", "ai reason hi");
        assertThat(r.tasks().get(0).score()).isEqualTo(scorer.score(tasks.get(1), today));
        assertThat(r.tasks().get(1).score()).isEqualTo(scorer.score(tasks.get(0), today));
    }

    @Test
    void aiEmptyFallsBackToRules() {
        List<Task> tasks = twoTasks();
        when(taskService.openTasks("u1")).thenReturn(tasks);
        when(ai.rerank(any(), any())).thenReturn(Optional.empty());

        PrioritizedResponse r = service.prioritize("u1");

        List<ScoredTask> expected = scorer.rank(tasks);
        assertThat(r.source()).isEqualTo(RankingSource.RULES);
        assertThat(r.tasks()).extracting(t -> t.task().getId())
                .containsExactlyElementsOf(expected.stream().map(s -> s.task().getId()).toList());
        assertThat(r.tasks()).extracting(RankedTask::rank).containsExactly(1, 2);
        assertThat(r.tasks()).extracting(RankedTask::reason)
                .containsExactlyElementsOf(expected.stream().map(ScoredTask::reason).toList());
        assertThat(r.tasks().get(0).reason()).isEqualTo("Due today · High priority");
    }

    @Test
    void overTheDailyLimitUsesRulesWithoutCallingAi() {
        when(taskService.openTasks("u1")).thenReturn(twoTasks());
        when(limiter.tryAcquire("u1")).thenReturn(false);

        PrioritizedResponse r = service.prioritize("u1");

        assertThat(r.source()).isEqualTo(RankingSource.RULES);
        assertThat(r.tasks()).hasSize(2);
        verify(ai, never()).rerank(any(), any());
    }

    @Test
    void cachedResultsDoNotUseTheDailyLimit() {
        when(taskService.openTasks("u1")).thenReturn(twoTasks());
        when(ai.rerank(any(), any())).thenReturn(Optional.of(aiOrder()));

        service.prioritize("u1");
        service.prioritize("u1");

        verify(limiter, times(1)).tryAcquire("u1");
    }

    @Test
    void zeroTasksReturnsEmptyRulesWithoutCallingAi() {
        when(taskService.openTasks("u1")).thenReturn(List.of());

        PrioritizedResponse r = service.prioritize("u1");

        assertThat(r.source()).isEqualTo(RankingSource.RULES);
        assertThat(r.tasks()).isEmpty();
        verify(ai, never()).rerank(any(), any());
    }

    @Test
    void moreThan50TasksSkipsAi() {
        List<Task> tasks = new ArrayList<>();
        for (int i = 0; i < PrioritizationService.AI_MAX_TASKS + 1; i++) {
            tasks.add(task("t" + i, LOW, null, created));
        }
        when(taskService.openTasks("u1")).thenReturn(tasks);

        PrioritizedResponse r = service.prioritize("u1");

        assertThat(r.source()).isEqualTo(RankingSource.RULES);
        assertThat(r.tasks()).hasSize(51);
        verify(ai, never()).rerank(any(), any());
    }

    @Test
    void secondCallWithUnchangedTasksHitsCache() {
        when(taskService.openTasks("u1")).thenReturn(twoTasks());
        when(ai.rerank(any(), any())).thenReturn(Optional.of(aiOrder()));

        PrioritizedResponse first = service.prioritize("u1");
        clock.advance(Duration.ofMinutes(5));
        PrioritizedResponse second = service.prioritize("u1");

        verify(ai, times(1)).rerank(any(), any());
        assertThat(second.generatedAt()).isEqualTo(first.generatedAt());
        assertThat(second.source()).isEqualTo(RankingSource.AI);
    }

    @Test
    void changedTaskUpdatedAtMissesCache() {
        when(taskService.openTasks("u1")).thenReturn(twoTasks(),
                List.of(task("hi", HIGH, today, created.plusSeconds(60)), task("lo", LOW, null, created)));
        when(ai.rerank(any(), any())).thenReturn(Optional.of(aiOrder()));

        service.prioritize("u1");
        service.prioritize("u1");

        verify(ai, times(2)).rerank(any(), any());
    }

    @Test
    void rulesResultsAreNotCached() {
        when(taskService.openTasks("u1")).thenReturn(twoTasks());
        when(ai.rerank(any(), any())).thenReturn(Optional.empty());

        service.prioritize("u1");
        service.prioritize("u1");

        verify(ai, times(2)).rerank(any(), any());
    }

    @Test
    void newDayMissesCache() {
        when(taskService.openTasks("u1")).thenReturn(twoTasks());
        when(ai.rerank(any(), any())).thenReturn(Optional.of(aiOrder()));

        service.prioritize("u1");
        clock.advance(Duration.ofDays(1));
        service.prioritize("u1");

        verify(ai, times(2)).rerank(any(), any());
    }
}
