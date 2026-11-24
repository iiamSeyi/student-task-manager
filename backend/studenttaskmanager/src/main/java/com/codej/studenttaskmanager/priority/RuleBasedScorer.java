package com.codej.studenttaskmanager.priority;

import com.codej.studenttaskmanager.task.Task;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/** Deterministic deadline/priority scorer: score 0-100, higher means do it sooner. */
@Component
public class RuleBasedScorer {

    private static final Comparator<ScoredTask> ORDER = Comparator
            .comparingDouble(ScoredTask::score).reversed()
            .thenComparing(s -> s.task().getDueDate(), Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(s -> s.task().getCreatedAt(), Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(s -> s.task().getId(), Comparator.nullsLast(Comparator.naturalOrder()));

    private final Clock clock;

    public RuleBasedScorer(Clock clock) {
        this.clock = clock;
    }

    public List<ScoredTask> rank(List<Task> tasks) {
        LocalDate today = LocalDate.now(clock);
        return tasks.stream()
                .map(t -> new ScoredTask(t, score(t, today), reason(t, today)))
                .sorted(ORDER)
                .toList();
    }

    public double score(Task t, LocalDate today) {
        double urgency = 0.0;
        if (t.getDueDate() != null) {
            long days = ChronoUnit.DAYS.between(today, t.getDueDate());
            urgency = days < 0 ? 1.0 : 0.9 / (1 + days / 3.0);
        }
        double raw = 70 * urgency + 30 * t.getPriority().weight();
        return Math.round(raw * 100.0) / 100.0;
    }

    public String reason(Task t, LocalDate today) {
        String priority = t.getPriority().label() + " priority";
        if (t.getDueDate() == null) {
            return "No due date · " + priority;
        }
        long days = ChronoUnit.DAYS.between(today, t.getDueDate());
        String due;
        if (days < 0) {
            long over = -days;
            due = "Overdue by " + over + (over == 1 ? " day" : " days");
        } else if (days == 0) {
            due = "Due today";
        } else if (days == 1) {
            due = "Due tomorrow";
        } else {
            due = "Due in " + days + " days";
        }
        return due + " · " + priority;
    }
}
