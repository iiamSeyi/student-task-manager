package com.codej.studenttaskmanager.schedule;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.codej.studenttaskmanager.task.Task;

public final class ScheduleValidator {

    private static final DateTimeFormatter HH_MM =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);
    static final int WINDOW_DAYS = 7;
    static final int MIN_DURATION = 30;
    static final int MAX_DURATION = 180;
    private static final int DAY_START_MINUTE = 7 * 60;
    private static final int DAY_END_MINUTE = 23 * 60;

    private ScheduleValidator() {
    }

    /**
     * True when every session is for a known open task, inside the 7-day window starting at {@code start},
     * not after the task's due date (overdue tasks only on {@code start}), 30-180 minutes long, between
     * 07:00 and 23:00, non-overlapping, and no day exceeds {@code hoursPerDay}.
     */
    public static boolean isValid(
            List<StudySession> sessions, Map<String, Task> openTasks, LocalDate start, int hoursPerDay) {
        if (sessions == null || sessions.isEmpty() || openTasks == null || start == null) {
            return false;
        }
        LocalDate last = start.plusDays(WINDOW_DAYS - 1L);
        Map<LocalDate, List<int[]>> byDay = new HashMap<>();
        for (StudySession s : sessions) {
            if (s == null || s.taskId() == null || s.date() == null || s.time() == null) {
                return false;
            }
            Task task = openTasks.get(s.taskId());
            if (task == null || s.date().isBefore(start) || s.date().isAfter(last)) {
                return false;
            }
            LocalDate due = task.getDueDate();
            if (due != null && s.date().isAfter(due.isBefore(start) ? start : due)) {
                return false;
            }
            if (s.durationMinutes() < MIN_DURATION || s.durationMinutes() > MAX_DURATION) {
                return false;
            }
            int begin;
            try {
                LocalTime t = LocalTime.parse(s.time(), HH_MM);
                begin = t.getHour() * 60 + t.getMinute();
            } catch (DateTimeException e) {
                return false;
            }
            int end = begin + s.durationMinutes();
            if (begin < DAY_START_MINUTE || end > DAY_END_MINUTE) {
                return false;
            }
            byDay.computeIfAbsent(s.date(), d -> new ArrayList<>()).add(new int[] {begin, end});
        }
        for (List<int[]> day : byDay.values()) {
            int total = 0;
            for (int i = 0; i < day.size(); i++) {
                total += day.get(i)[1] - day.get(i)[0];
                for (int j = i + 1; j < day.size(); j++) {
                    if (day.get(i)[0] < day.get(j)[1] && day.get(j)[0] < day.get(i)[1]) {
                        return false;
                    }
                }
            }
            if (total > hoursPerDay * 60) {
                return false;
            }
        }
        return true;
    }
}
