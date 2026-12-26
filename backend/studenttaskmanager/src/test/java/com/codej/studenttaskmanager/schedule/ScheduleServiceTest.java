package com.codej.studenttaskmanager.schedule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codej.studenttaskmanager.ai.AiCallLimiter;
import com.codej.studenttaskmanager.common.NotFoundException;
import com.codej.studenttaskmanager.priority.PrioritizationService;
import com.codej.studenttaskmanager.priority.PrioritizedResponse;
import com.codej.studenttaskmanager.priority.RankedTask;
import com.codej.studenttaskmanager.priority.RankingSource;
import com.codej.studenttaskmanager.task.Task;
import com.codej.studenttaskmanager.task.TaskService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ScheduleServiceTest {

    static final LocalDate TODAY = LocalDate.of(2026, 11, 24); // Tuesday
    static final Instant NOW = Instant.parse("2026-11-24T12:00:00Z");

    PrioritizationService prioritization = mock(PrioritizationService.class);
    GreedyScheduler greedy = mock(GreedyScheduler.class);
    AiScheduler ai = mock(AiScheduler.class);
    AiCallLimiter limiter = mock(AiCallLimiter.class);
    TaskService tasks = mock(TaskService.class);
    ScheduleRepository repo = mock(ScheduleRepository.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    ScheduleService service;

    List<RankedTask> ranked;

    @BeforeEach
    void setUp() {
        service = new ScheduleService(prioritization, greedy, ai, limiter, tasks, repo, clock);
        when(limiter.tryAcquire("u1")).thenReturn(true);
        Task a = Task.builder().id("a").title("A").build();
        ranked = List.of(new RankedTask(a, 1, 50, "r"));
        when(prioritization.prioritize("u1"))
                .thenReturn(new PrioritizedResponse(RankingSource.RULES, NOW, ranked));
        when(repo.save(any(Schedule.class))).thenAnswer(i -> i.getArgument(0));
    }

    static StudySession session(String taskId, LocalDate date, String time) {
        return new StudySession(taskId, taskId.toUpperCase(), date, time, 60, SessionType.STUDY);
    }

    static Task open(String id) {
        return Task.builder().id(id).title(id).build();
    }

    @Test
    void generateUsesAiWhenAvailableAndPersistsReplacingPrevious() {
        List<StudySession> planned = List.of(session("a", TODAY.plusDays(1), "18:00"),
                session("a", TODAY.plusDays(1), "09:00"));
        when(ai.plan(ranked, TODAY, 3)).thenReturn(Optional.of(planned));
        when(repo.findByUserId("u1")).thenReturn(Optional.of(Schedule.builder().id("old").userId("u1").build()));

        ScheduleResponse r = service.generate("u1", 3);

        assertThat(r.source()).isEqualTo(RankingSource.AI);
        assertThat(r.stale()).isFalse();
        assertThat(r.generatedAt()).isEqualTo(NOW);
        assertThat(r.days()).hasSize(7);
        assertThat(r.days().get(0).date()).isEqualTo(TODAY);
        assertThat(r.days().get(0).name()).isEqualTo("Tuesday");
        assertThat(r.days().get(1).sessions()).extracting(SessionView::time).containsExactly("09:00", "18:00");
        ArgumentCaptor<Schedule> saved = ArgumentCaptor.forClass(Schedule.class);
        verify(repo).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo("old");
        assertThat(saved.getValue().getUserId()).isEqualTo("u1");
        assertThat(saved.getValue().getSource()).isEqualTo(RankingSource.AI);
        assertThat(saved.getValue().getWindowStart()).isEqualTo(TODAY);
        assertThat(saved.getValue().getHoursPerDay()).isEqualTo(3);
        assertThat(saved.getValue().getSessions()).isEqualTo(planned);
    }

    @Test
    void overTheDailyLimitUsesGreedyWithoutCallingAi() {
        when(limiter.tryAcquire("u1")).thenReturn(false);
        when(greedy.allocate(ranked, 2)).thenReturn(List.of(session("a", TODAY, "18:00")));
        when(repo.findByUserId("u1")).thenReturn(Optional.empty());

        ScheduleResponse r = service.generate("u1", 2);

        assertThat(r.source()).isEqualTo(RankingSource.RULES);
        verify(ai, never()).plan(any(), any(), anyInt());
    }

    @Test
    void withNoTasksTheDailyLimitIsNotUsed() {
        when(prioritization.prioritize("u1"))
                .thenReturn(new PrioritizedResponse(RankingSource.RULES, NOW, List.of()));
        when(greedy.allocate(List.of(), 2)).thenReturn(List.of());
        when(repo.findByUserId("u1")).thenReturn(Optional.empty());

        service.generate("u1", 2);

        verify(limiter, never()).tryAcquire(any());
    }

    @Test
    void aiReceivesAtMostAiMaxTasksButGreedyGetsAll() {
        List<RankedTask> many = new java.util.ArrayList<>();
        for (int i = 1; i <= PrioritizationService.AI_MAX_TASKS + 1; i++) {
            many.add(new RankedTask(Task.builder().id("t" + i).title("T" + i).build(), i, 50, "r"));
        }
        when(prioritization.prioritize("u1"))
                .thenReturn(new PrioritizedResponse(RankingSource.RULES, NOW, many));
        when(ai.plan(any(), any(), anyInt())).thenReturn(Optional.empty());
        when(greedy.allocate(any(), anyInt())).thenReturn(List.of());
        when(repo.findByUserId("u1")).thenReturn(Optional.empty());

        service.generate("u1", 2);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<RankedTask>> sent = ArgumentCaptor.forClass(List.class);
        verify(ai).plan(sent.capture(), eq(TODAY), eq(2));
        assertThat(sent.getValue()).hasSize(PrioritizationService.AI_MAX_TASKS)
                .isEqualTo(many.subList(0, PrioritizationService.AI_MAX_TASKS));
        verify(greedy).allocate(many, 2);
    }

    @Test
    void generateFallsBackToGreedy() {
        List<StudySession> allocated = List.of(session("a", TODAY, "09:00"));
        when(ai.plan(any(), any(), anyInt())).thenReturn(Optional.empty());
        when(greedy.allocate(ranked, 2)).thenReturn(allocated);
        when(repo.findByUserId("u1")).thenReturn(Optional.empty());

        ScheduleResponse r = service.generate("u1", 2);

        assertThat(r.source()).isEqualTo(RankingSource.RULES);
        assertThat(r.days().get(0).sessions()).extracting(SessionView::taskId).containsExactly("a");
        ArgumentCaptor<Schedule> saved = ArgumentCaptor.forClass(Schedule.class);
        verify(repo).save(saved.capture());
        assertThat(saved.getValue().getId()).isNull();
        assertThat(saved.getValue().getSessions()).isEqualTo(allocated);
    }

    @Test
    void alwaysSevenDaysEvenIfEmpty() {
        when(prioritization.prioritize("u1"))
                .thenReturn(new PrioritizedResponse(RankingSource.RULES, NOW, List.of()));
        when(ai.plan(any(), any(), anyInt())).thenReturn(Optional.empty());
        when(greedy.allocate(any(), eq(2))).thenReturn(List.of());
        when(repo.findByUserId("u1")).thenReturn(Optional.empty());

        ScheduleResponse r = service.generate("u1", 2);

        assertThat(r.days()).hasSize(7);
        assertThat(r.days()).allSatisfy(d -> assertThat(d.sessions()).isEmpty());
        assertThat(r.stale()).isFalse();
    }

    @Test
    void latestDropsPastDaysAndClosedTasksAndMarksStale() {
        LocalDate start = LocalDate.of(2026, 11, 22);
        when(repo.findByUserId("u1")).thenReturn(Optional.of(Schedule.builder().id("s").userId("u1")
                .source(RankingSource.AI).generatedAt(NOW).windowStart(start).hoursPerDay(2)
                .sessions(List.of(session("a", start, "09:00"), session("a", TODAY, "09:00"),
                        session("b", TODAY, "10:00")))
                .build()));
        when(tasks.openTasks("u1")).thenReturn(List.of(open("a")));

        ScheduleResponse r = service.latest("u1");

        assertThat(r.stale()).isTrue();
        assertThat(r.source()).isEqualTo(RankingSource.AI);
        assertThat(r.days()).hasSize(5);
        assertThat(r.days().get(0).date()).isEqualTo(TODAY);
        assertThat(r.days().get(4).date()).isEqualTo(start.plusDays(6));
        assertThat(r.days().get(0).sessions()).extracting(SessionView::taskId).containsExactly("a");
    }

    @Test
    void latestFreshWhenNothingDropped() {
        when(repo.findByUserId("u1")).thenReturn(Optional.of(Schedule.builder().id("s").userId("u1")
                .source(RankingSource.RULES).generatedAt(NOW).windowStart(TODAY).hoursPerDay(2)
                .sessions(List.of(session("a", TODAY, "09:00"))).build()));
        when(tasks.openTasks("u1")).thenReturn(List.of(open("a")));

        ScheduleResponse r = service.latest("u1");

        assertThat(r.stale()).isFalse();
        assertThat(r.days()).hasSize(7);
    }

    @Test
    void latestStaleWhenAllWindowInThePast() {
        LocalDate start = TODAY.minusDays(10);
        when(repo.findByUserId("u1")).thenReturn(Optional.of(Schedule.builder().id("s").userId("u1")
                .source(RankingSource.RULES).generatedAt(NOW).windowStart(start).hoursPerDay(2)
                .sessions(List.of(session("a", start, "09:00"))).build()));
        when(tasks.openTasks("u1")).thenReturn(List.of(open("a")));

        ScheduleResponse r = service.latest("u1");

        assertThat(r.days()).isEmpty();
        assertThat(r.stale()).isTrue();
    }

    @Test
    void latestMissingIsNotFound() {
        when(repo.findByUserId("u1")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.latest("u1")).isInstanceOf(NotFoundException.class);
    }
}
