package com.codej.studenttaskmanager.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.codej.studenttaskmanager.task.Priority;
import com.codej.studenttaskmanager.task.Task;

class ScheduleValidatorTest {

    private static final LocalDate START = LocalDate.of(2026, 11, 24);

    private static Task task(String id, LocalDate due) {
        return Task.builder().id(id).title("T" + id).dueDate(due).priority(Priority.HIGH).build();
    }

    private final Map<String, Task> open = Map.of(
            "a", task("a", START.plusDays(3)),
            "late", task("late", START.minusDays(2)),
            "nodue", task("nodue", null));

    private static StudySession s(String id, LocalDate date, String time, int minutes) {
        return new StudySession(id, "T" + id, date, time, minutes, SessionType.STUDY);
    }

    private boolean valid(StudySession... sessions) {
        return ScheduleValidator.isValid(List.of(sessions), open, START, 2);
    }

    @Test
    void validBasePasses() {
        assertThat(valid(s("a", START, "18:00", 60))).isTrue();
    }

    @Test
    void dateBeforeStartIsInvalid() {
        assertThat(valid(s("a", START.minusDays(1), "18:00", 60))).isFalse();
    }

    @Test
    void dateAfterWindowIsInvalid() {
        assertThat(valid(s("nodue", START.plusDays(7), "18:00", 60))).isFalse();
    }

    @Test
    void lastDayOfWindowIsValid() {
        assertThat(valid(s("nodue", START.plusDays(6), "18:00", 60))).isTrue();
    }

    @Test
    void startBefore0700IsInvalid() {
        assertThat(valid(s("a", START, "06:30", 60))).isFalse();
    }

    @Test
    void endingAfter2300IsInvalid() {
        assertThat(valid(s("a", START, "22:30", 60))).isFalse();
    }

    @Test
    void unparseableTimeIsInvalid() {
        assertThat(valid(s("a", START, "6pm", 60))).isFalse();
    }

    @Test
    void timeWithSecondsIsInvalid() {
        assertThat(valid(s("a", START, "18:00:30", 60))).isFalse();
    }

    @Test
    void overlapOnSameDayIsInvalid() {
        assertThat(valid(s("a", START, "18:00", 60), s("a", START, "18:30", 30))).isFalse();
    }

    @Test
    void backToBackIsValid() {
        assertThat(valid(s("a", START, "18:00", 60), s("a", START, "19:00", 30))).isTrue();
    }

    @Test
    void dayTotalOverLimitIsInvalid() {
        assertThat(valid(s("a", START, "10:00", 60), s("a", START, "13:00", 60), s("a", START, "16:00", 30)))
                .isFalse();
    }

    @Test
    void unknownTaskIsInvalid() {
        assertThat(valid(s("zzz", START, "18:00", 60))).isFalse();
    }

    @Test
    void sessionAfterDueDateIsInvalid() {
        assertThat(valid(s("a", START.plusDays(4), "18:00", 60))).isFalse();
    }

    @Test
    void sessionOnDueDateIsValid() {
        assertThat(valid(s("a", START.plusDays(3), "18:00", 60))).isTrue();
    }

    @Test
    void overdueTaskTodayIsValid() {
        assertThat(valid(s("late", START, "18:00", 60))).isTrue();
    }

    @Test
    void overdueTaskTomorrowIsInvalid() {
        assertThat(valid(s("late", START.plusDays(1), "18:00", 60))).isFalse();
    }

    @Test
    void durationBelowMinimumIsInvalid() {
        assertThat(valid(s("a", START, "18:00", 15))).isFalse();
    }

    @Test
    void durationAboveMaximumIsInvalid() {
        assertThat(ScheduleValidator.isValid(List.of(s("a", START, "10:00", 200)), open, START, 4)).isFalse();
    }
}
