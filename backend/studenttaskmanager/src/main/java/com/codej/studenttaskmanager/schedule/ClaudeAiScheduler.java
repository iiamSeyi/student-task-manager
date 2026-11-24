package com.codej.studenttaskmanager.schedule;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.codej.studenttaskmanager.ai.AiUnavailableException;
import com.codej.studenttaskmanager.ai.ClaudeGateway;
import com.codej.studenttaskmanager.priority.RankedTask;
import com.codej.studenttaskmanager.task.Task;

import tools.jackson.databind.json.JsonMapper;

@Component
public class ClaudeAiScheduler implements AiScheduler {

    private static final Logger log = LoggerFactory.getLogger(ClaudeAiScheduler.class);
    private static final int MAX_DESCRIPTION = 300;

    static final String SYSTEM_PROMPT = """
            You build a student's study schedule for the 7 given dates from their ranked open tasks.
            Rules, all of which are enforced and a schedule that breaks any of them is discarded:
            - Only use the 7 dates provided, and only task ids from the task list.
            - Never schedule a task after its dueDate. A task whose dueDate is already before the first date
              may be scheduled on the first date only.
            - Each session starts at or after 07:00 and ends at or before 23:00. Use "HH:mm" 24-hour times.
            - Each session lasts between 30 and 180 minutes.
            - Sessions on the same date must not overlap.
            - The total session time on any one date must not exceed hoursPerDay hours.
            - type is exactly one of "Study", "Review" or "Work". Use "Review" for exams and quizzes,
              "Work" for assignments and projects, and "Study" otherwise.
            Give sessions to higher-ranked (rank 1 is most urgent) and sooner-due tasks first.
            Return sessions as {date (YYYY-MM-DD), taskId, time, durationMinutes, type}.
            """;

    private final ClaudeGateway gateway;
    private final JsonMapper mapper;

    public ClaudeAiScheduler(ClaudeGateway gateway, JsonMapper mapper) {
        this.gateway = gateway;
        this.mapper = mapper;
    }

    @Override
    public Optional<List<StudySession>> plan(List<RankedTask> ranked, LocalDate start, int hoursPerDay) {
        if (ranked == null || ranked.isEmpty() || !gateway.isEnabled()) {
            return Optional.empty();
        }
        try {
            AiScheduleResponse response = gateway.complete(SYSTEM_PROMPT, buildUserPrompt(ranked, start, hoursPerDay),
                    AiScheduleResponse.class);
            List<StudySession> sessions = convert(response, ranked);
            Map<String, Task> open = new LinkedHashMap<>();
            ranked.forEach(r -> open.put(r.task().getId(), r.task()));
            if (sessions == null || !ScheduleValidator.isValid(sessions, open, start, hoursPerDay)) {
                log.warn("AI schedule rejected: output failed validation");
                return Optional.empty();
            }
            return Optional.of(sessions);
        } catch (AiUnavailableException e) {
            log.warn("AI schedule unavailable: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** Maps AI output to sessions with titles from our tasks; null when anything cannot be parsed. */
    private static List<StudySession> convert(AiScheduleResponse response, List<RankedTask> ranked) {
        if (response == null || response.sessions() == null) {
            return null;
        }
        Map<String, String> titles = new LinkedHashMap<>();
        ranked.forEach(r -> titles.put(r.task().getId(), r.task().getTitle()));
        List<StudySession> out = new ArrayList<>();
        for (AiSession a : response.sessions()) {
            if (a == null || a.date() == null || a.type() == null || !titles.containsKey(a.taskId())) {
                return null;
            }
            try {
                out.add(new StudySession(a.taskId(), titles.get(a.taskId()), LocalDate.parse(a.date()), a.time(),
                        a.durationMinutes(), SessionType.fromLabel(a.type())));
            } catch (DateTimeException | IllegalArgumentException e) {
                return null;
            }
        }
        return out;
    }

    private String buildUserPrompt(List<RankedTask> ranked, LocalDate start, int hoursPerDay) {
        List<String> dates = new ArrayList<>();
        for (int i = 0; i < ScheduleValidator.WINDOW_DAYS; i++) {
            dates.add(start.plusDays(i).toString());
        }
        List<Map<String, Object>> tasks = ranked.stream().map(ClaudeAiScheduler::toPromptTask).toList();
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("dates", dates);
        root.put("hoursPerDay", hoursPerDay);
        root.put("tasks", tasks);
        return mapper.writeValueAsString(root);
    }

    private static Map<String, Object> toPromptTask(RankedTask r) {
        Task t = r.task();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("title", t.getTitle());
        m.put("course", t.getCourse());
        m.put("description", truncate(t.getDescription()));
        m.put("dueDate", t.getDueDate() == null ? null : t.getDueDate().toString());
        m.put("priority", t.getPriority() == null ? null : t.getPriority().label());
        m.put("rank", r.rank());
        return m;
    }

    private static String truncate(String d) {
        if (d == null) {
            return null;
        }
        return d.length() <= MAX_DESCRIPTION ? d : d.substring(0, MAX_DESCRIPTION);
    }
}
