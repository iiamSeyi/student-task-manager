package com.codej.studenttaskmanager.schedule;

import com.codej.studenttaskmanager.priority.RankedTask;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/** Rules-based fallback: places one-hour blocks for ranked tasks over the next 7 days. */
@Component
public class GreedyScheduler {

    private static final int WINDOW_DAYS = 7;
    private static final int BLOCK_MINUTES = 60;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final Clock clock;

    public GreedyScheduler(Clock clock) {
        this.clock = clock;
    }

    public static LocalTime dayStart(int hoursPerDay) {
        return LocalTime.of(hoursPerDay <= 5 ? 18 : 23 - hoursPerDay, 0);
    }

    public List<StudySession> allocate(List<RankedTask> ranked, int hoursPerDay) {
        LocalDate today = LocalDate.now(clock);
        LocalTime start = dayStart(hoursPerDay);
        int[] used = new int[WINDOW_DAYS];
        List<StudySession> sessions = new ArrayList<>();

        for (RankedTask rt : ranked) {
            LocalDate due = rt.task().getDueDate();
            int lastDay = WINDOW_DAYS - 1;
            int blocks = 2;
            if (due != null) {
                long daysUntilDue = ChronoUnit.DAYS.between(today, due);
                // overdue tasks (negative) are scheduled today only
                lastDay = (int) Math.max(0, Math.min(lastDay, daysUntilDue));
                if (daysUntilDue <= 1) {
                    blocks = 1;
                }
            }
            for (int b = 0; b < blocks; b++) {
                for (int day = 0; day <= lastDay; day++) {
                    if (used[day] < hoursPerDay) {
                        LocalTime time = start.plusHours(used[day]);
                        used[day]++;
                        sessions.add(new StudySession(rt.task().getId(), rt.task().getTitle(),
                                today.plusDays(day), time.format(TIME), BLOCK_MINUTES, SessionType.STUDY));
                        break;
                    }
                }
            }
        }
        sessions.sort(Comparator.comparing(StudySession::date).thenComparing(StudySession::time));
        return sessions;
    }
}
