package com.codej.studenttaskmanager.priority;

import static org.assertj.core.api.Assertions.assertThat;

import com.codej.studenttaskmanager.task.Priority;
import com.codej.studenttaskmanager.task.Task;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class RankingCacheTest {

    private final LocalDate today = LocalDate.of(2026, 11, 24);
    private final Instant t0 = Instant.parse("2026-11-20T10:00:00Z");

    private Task task(String id, Instant updatedAt) {
        return Task.builder().id(id).priority(Priority.LOW).updatedAt(updatedAt).build();
    }

    @Test
    void keyIsStableUnderTaskOrder() {
        Task a = task("a", t0);
        Task b = task("b", t0);
        assertThat(RankingCache.key("u1", today, List.of(a, b)))
                .isEqualTo(RankingCache.key("u1", today, List.of(b, a)));
    }

    @Test
    void keyChangesWhenUpdatedAtChanges() {
        String before = RankingCache.key("u1", today, List.of(task("a", t0), task("b", t0)));
        String after = RankingCache.key("u1", today, List.of(task("a", t0), task("b", t0.plusSeconds(1))));
        assertThat(after).isNotEqualTo(before);
    }

    @Test
    void keyChangesWhenDateOrUserChanges() {
        List<Task> tasks = List.of(task("a", t0));
        String base = RankingCache.key("u1", today, tasks);
        assertThat(RankingCache.key("u1", today.plusDays(1), tasks)).isNotEqualTo(base);
        assertThat(RankingCache.key("u2", today, tasks)).isNotEqualTo(base);
    }

    @Test
    void putThenGetReturnsValueAndMissIsEmpty() {
        RankingCache cache = new RankingCache();
        PrioritizedResponse r = new PrioritizedResponse(RankingSource.AI, t0, List.of());
        assertThat(cache.get("k")).isEmpty();
        cache.put("k", r);
        assertThat(cache.get("k")).containsSame(r);
    }
}
