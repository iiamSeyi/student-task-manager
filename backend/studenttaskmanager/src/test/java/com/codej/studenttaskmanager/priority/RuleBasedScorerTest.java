package com.codej.studenttaskmanager.priority;

import static com.codej.studenttaskmanager.task.Priority.HIGH;
import static com.codej.studenttaskmanager.task.Priority.LOW;
import static com.codej.studenttaskmanager.task.Priority.MEDIUM;
import static org.assertj.core.api.Assertions.assertThat;

import com.codej.studenttaskmanager.task.Priority;
import com.codej.studenttaskmanager.task.Task;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class RuleBasedScorerTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-24T12:00:00Z"), ZoneOffset.UTC);
    private final RuleBasedScorer scorer = new RuleBasedScorer(clock);
    private final LocalDate today = LocalDate.now(clock);

    private Task task(String id, Priority priority, LocalDate dueDate) {
        return Task.builder().id(id).priority(priority).dueDate(dueDate).build();
    }

    private List<String> ids(List<ScoredTask> ranked) {
        return ranked.stream().map(s -> s.task().getId()).toList();
    }

    @Test
    void overdueHighOutranksEverything() {
        var r = scorer.rank(List.of(
                task("a", LOW, today), task("b", HIGH, today),
                task("c", HIGH, today.minusDays(1)), task("d", MEDIUM, null)));
        assertThat(r.get(0).task().getId()).isEqualTo("c");
    }

    @Test
    void samePrioritySoonerRanksHigher() {
        var r = scorer.rank(List.of(task("late", MEDIUM, today.plusDays(5)), task("soon", MEDIUM, today.plusDays(2))));
        assertThat(ids(r)).containsExactly("soon", "late");
    }

    @Test
    void sameDueDateHigherPriorityRanksHigher() {
        var r = scorer.rank(List.of(task("low", LOW, today.plusDays(3)), task("high", HIGH, today.plusDays(3))));
        assertThat(ids(r)).containsExactly("high", "low");
    }

    @Test
    void lowDueTodayBeatsHighDueIn30Days() {
        var r = scorer.rank(List.of(task("far", HIGH, today.plusDays(30)), task("now", LOW, today)));
        assertThat(ids(r)).containsExactly("now", "far");
    }

    @Test
    void noDueDateSortsBelowDatedSamePriority() {
        var r = scorer.rank(List.of(task("none", MEDIUM, null), task("dated", MEDIUM, today.plusDays(365))));
        assertThat(ids(r)).containsExactly("dated", "none");
    }

    @Test
    void deterministic() {
        List<Task> tasks = new ArrayList<>();
        Priority[] ps = Priority.values();
        for (int i = 0; i < 20; i++) {
            tasks.add(task("t" + i, ps[i % 3], i % 4 == 0 ? null : today.plusDays(i % 7 - 2)));
        }
        List<String> expected = ids(scorer.rank(tasks));
        for (int seed = 0; seed < 5; seed++) {
            List<Task> shuffled = new ArrayList<>(tasks);
            Collections.shuffle(shuffled, new Random(seed));
            assertThat(ids(scorer.rank(shuffled))).isEqualTo(expected);
        }
    }

    @Test
    void tieBreaksByDueDateThenCreatedAt() {
        Task later = task("later", MEDIUM, null);
        later.setCreatedAt(Instant.parse("2026-11-02T00:00:00Z"));
        Task earlier = task("earlier", MEDIUM, null);
        earlier.setCreatedAt(Instant.parse("2026-11-01T00:00:00Z"));
        assertThat(ids(scorer.rank(List.of(later, earlier)))).containsExactly("earlier", "later");
    }

    @Test
    void tieBreaksByDueDateBeforeCreatedAt() {
        // Scores are rounded to 2 decimals, so far-away dates can tie; the sooner due date wins.
        Task a = task("a", MEDIUM, today.plusDays(100000));
        Task b = task("b", MEDIUM, today.plusDays(100001));
        a.setCreatedAt(Instant.parse("2026-11-02T00:00:00Z"));
        b.setCreatedAt(Instant.parse("2026-11-01T00:00:00Z"));
        assertThat(scorer.score(a, today)).isEqualTo(scorer.score(b, today));
        assertThat(ids(scorer.rank(List.of(b, a)))).containsExactly("a", "b");
    }

    @Test
    void scoreIsBetween0And100() {
        List<Task> all = new ArrayList<>();
        for (Priority p : Priority.values()) {
            all.add(task("n" + p, p, null));
            for (int d : new int[] {-400, -1, 0, 1, 3, 30, 365, 100000}) {
                all.add(task(p + "" + d, p, today.plusDays(d)));
            }
        }
        for (Task t : all) {
            assertThat(scorer.score(t, today)).isBetween(0.0, 100.0);
        }
        assertThat(scorer.score(task("x", HIGH, today.minusDays(1)), today)).isEqualTo(100.0);
    }

    @Test
    void reasons() {
        assertThat(scorer.reason(task("a", HIGH, today.minusDays(2)), today)).isEqualTo("Overdue by 2 days · High priority");
        assertThat(scorer.reason(task("a", HIGH, today.minusDays(1)), today)).isEqualTo("Overdue by 1 day · High priority");
        assertThat(scorer.reason(task("a", MEDIUM, today), today)).isEqualTo("Due today · Medium priority");
        assertThat(scorer.reason(task("a", LOW, today.plusDays(1)), today)).isEqualTo("Due tomorrow · Low priority");
        assertThat(scorer.reason(task("a", LOW, today.plusDays(5)), today)).isEqualTo("Due in 5 days · Low priority");
        assertThat(scorer.reason(task("a", LOW, null), today)).isEqualTo("No due date · Low priority");
    }

    @Test
    void rankPopulatesScoreAndReason() {
        var r = scorer.rank(List.of(task("a", HIGH, today)));
        assertThat(r.get(0).score()).isEqualTo(93.0);
        assertThat(r.get(0).reason()).isEqualTo("Due today · High priority");
    }
}
