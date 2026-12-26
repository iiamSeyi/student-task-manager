package com.codej.studenttaskmanager.schedule;

import com.codej.studenttaskmanager.ai.AiCallLimiter;
import com.codej.studenttaskmanager.common.NotFoundException;
import com.codej.studenttaskmanager.priority.PrioritizationService;
import com.codej.studenttaskmanager.priority.RankedTask;
import com.codej.studenttaskmanager.priority.RankingSource;
import com.codej.studenttaskmanager.task.Task;
import com.codej.studenttaskmanager.task.TaskService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class ScheduleService {

    static final int WINDOW_DAYS = 7;

    private final PrioritizationService prioritization;
    private final GreedyScheduler greedy;
    private final AiScheduler ai;
    private final AiCallLimiter limiter;
    private final TaskService taskService;
    private final ScheduleRepository repository;
    private final Clock clock;

    public ScheduleService(PrioritizationService prioritization, GreedyScheduler greedy, AiScheduler ai,
            AiCallLimiter limiter, TaskService taskService, ScheduleRepository repository, Clock clock) {
        this.prioritization = prioritization;
        this.greedy = greedy;
        this.ai = ai;
        this.limiter = limiter;
        this.taskService = taskService;
        this.repository = repository;
        this.clock = clock;
    }

    public ScheduleResponse generate(String userId, int hoursPerDay) {
        LocalDate today = LocalDate.now(clock);
        List<RankedTask> ranked = prioritization.prioritize(userId).tasks();
        Optional<List<StudySession>> planned = !ranked.isEmpty() && limiter.tryAcquire(userId)
                ? ai.plan(ranked.subList(0, Math.min(ranked.size(), PrioritizationService.AI_MAX_TASKS)), today,
                        hoursPerDay)
                : Optional.empty();
        RankingSource source = planned.isPresent() ? RankingSource.AI : RankingSource.RULES;
        List<StudySession> sessions = planned.orElseGet(() -> greedy.allocate(ranked, hoursPerDay));

        Schedule schedule = repository.findByUserId(userId).orElseGet(Schedule::new);
        schedule.setUserId(userId);
        schedule.setSource(source);
        schedule.setGeneratedAt(Instant.now(clock));
        schedule.setWindowStart(today);
        schedule.setHoursPerDay(hoursPerDay);
        schedule.setSessions(sessions);
        return toResponse(repository.save(schedule), today, sessions, false);
    }

    public ScheduleResponse latest(String userId) {
        Schedule schedule = repository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("No schedule has been generated yet"));
        LocalDate today = LocalDate.now(clock);
        Set<String> openIds = taskService.openTasks(userId).stream()
                .map(Task::getId).collect(Collectors.toSet());
        List<StudySession> upcoming = (schedule.getSessions() == null ? List.<StudySession>of() : schedule.getSessions())
                .stream().filter(s -> !s.date().isBefore(today)).toList();
        List<StudySession> kept = upcoming.stream().filter(s -> openIds.contains(s.taskId())).toList();
        boolean stale = !schedule.getWindowStart().equals(today) || kept.size() != upcoming.size();
        return toResponse(schedule, today, kept, stale);
    }

    private ScheduleResponse toResponse(Schedule schedule, LocalDate today, List<StudySession> sessions,
            boolean stale) {
        LocalDate windowStart = schedule.getWindowStart();
        LocalDate first = windowStart.isAfter(today) ? windowStart : today;
        LocalDate last = windowStart.plusDays(WINDOW_DAYS - 1);
        List<ScheduleDay> days = new ArrayList<>();
        for (LocalDate d = first; !d.isAfter(last); d = d.plusDays(1)) {
            LocalDate date = d;
            List<SessionView> views = sessions.stream()
                    .filter(s -> s.date().equals(date))
                    .sorted(Comparator.comparing(StudySession::time))
                    .map(s -> new SessionView(s.taskId(), s.title(), s.time(), s.durationMinutes(), s.type()))
                    .toList();
            days.add(new ScheduleDay(date, date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                    views));
        }
        return new ScheduleResponse(schedule.getSource(), schedule.getGeneratedAt(), stale, days);
    }
}
