package com.codej.studenttaskmanager.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import com.codej.studenttaskmanager.priority.RankedTask;
import com.codej.studenttaskmanager.task.Task;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class GreedySchedulerTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-24T12:00:00Z"), ZoneOffset.UTC);
    private final GreedyScheduler scheduler = new GreedyScheduler(clock);
    private final LocalDate today = LocalDate.of(2026, 11, 24);

    private RankedTask ranked(String id, int rank, LocalDate due) {
        Task task = Task.builder().id(id).title("T" + id).dueDate(due).build();
        return new RankedTask(task, rank, 1.0, "r");
    }

    private static String slot(StudySession s) {
        return s.taskId() + "@" + s.date() + "T" + s.time();
    }

    @Test
    void giveEachTaskTwoOneHourBlocksInRankOrder() {
        var result = scheduler.allocate(List.of(
                ranked("A", 1, today.plusDays(5)), ranked("B", 2, today.plusDays(5))), 2);

        assertThat(result).extracting(GreedySchedulerTest::slot).containsExactly(
                "A@2026-11-24T18:00", "A@2026-11-24T19:00",
                "B@2026-11-25T18:00", "B@2026-11-25T19:00");
    }

    @Test
    void taskDueTomorrowOrSoonerGetsOneBlock() {
        var result = scheduler.allocate(List.of(ranked("A", 1, today.plusDays(1))), 2);

        assertThat(result).extracting(GreedySchedulerTest::slot).containsExactly("A@2026-11-24T18:00");
    }

    @Test
    void overdueTaskOnlyScheduledToday() {
        var result = scheduler.allocate(List.of(ranked("A", 1, today.minusDays(3))), 2);

        assertThat(result).extracting(GreedySchedulerTest::slot).containsExactly("A@2026-11-24T18:00");
    }

    @Test
    void neverAfterDueDate() {
        var result = scheduler.allocate(List.of(
                ranked("A", 1, today), ranked("B", 2, today)), 1);

        assertThat(result).extracting(GreedySchedulerTest::slot).containsExactly("A@2026-11-24T18:00");
    }

    @Test
    void respectsHoursPerDayAndWindow() {
        List<RankedTask> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            tasks.add(ranked("t" + i, i + 1, null));
        }

        var result = scheduler.allocate(tasks, 1);

        assertThat(result).hasSize(7);
        assertThat(result).extracting(StudySession::date).containsExactly(
                today, today.plusDays(1), today.plusDays(2), today.plusDays(3),
                today.plusDays(4), today.plusDays(5), today.plusDays(6));
        assertThat(result).extracting(StudySession::time).containsOnly("18:00");
    }

    @Test
    void noDueDateUsesWholeWindow() {
        var result = scheduler.allocate(List.of(ranked("A", 1, null)), 1);

        assertThat(result).extracting(GreedySchedulerTest::slot).containsExactly(
                "A@2026-11-24T18:00", "A@2026-11-25T18:00");
    }

    @Test
    void dayStartFor8HoursIs1500() {
        assertThat(GreedyScheduler.dayStart(8)).isEqualTo(LocalTime.of(15, 0));
        assertThat(GreedyScheduler.dayStart(5)).isEqualTo(LocalTime.of(18, 0));
        assertThat(GreedyScheduler.dayStart(6)).isEqualTo(LocalTime.of(17, 0));
    }

    @Test
    void sessionsAreStudyType60Minutes() {
        var result = scheduler.allocate(List.of(ranked("A", 1, today.plusDays(3))), 3);

        assertThat(result).isNotEmpty().allSatisfy(s -> {
            assertThat(s.type()).isEqualTo(SessionType.STUDY);
            assertThat(s.durationMinutes()).isEqualTo(60);
            assertThat(s.title()).isEqualTo("TA");
        });
    }
}
