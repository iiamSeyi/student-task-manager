package com.codej.studenttaskmanager.reminder;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import com.codej.studenttaskmanager.task.Task;

/** The open tasks that belong in one person's morning email. */
public record Digest(List<Task> overdue, List<Task> today, List<Task> tomorrow) {

    /** Older overdue tasks are left out, so one forgotten task does not cause an email every day forever. */
    static final int OVERDUE_DAYS = 7;

    public static Digest of(List<Task> openTasks, LocalDate today) {
        List<Task> due = openTasks.stream()
                .filter(t -> t.isHasReminder() && t.getDueDate() != null)
                .filter(t -> t.getReminderChannel() == null || "Email".equals(t.getReminderChannel()))
                .sorted(Comparator.comparing(Task::getDueDate))
                .toList();
        return new Digest(
                due.stream().filter(t -> t.getDueDate().isBefore(today)
                        && !t.getDueDate().isBefore(today.minusDays(OVERDUE_DAYS))).toList(),
                due.stream().filter(t -> t.getDueDate().equals(today)).toList(),
                due.stream().filter(t -> t.getDueDate().equals(today.plusDays(1))).toList());
    }

    public boolean isEmpty() {
        return overdue.isEmpty() && today.isEmpty() && tomorrow.isEmpty();
    }
}
