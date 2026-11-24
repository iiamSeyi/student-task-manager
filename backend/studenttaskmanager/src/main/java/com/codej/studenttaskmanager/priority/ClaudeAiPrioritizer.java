package com.codej.studenttaskmanager.priority;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.codej.studenttaskmanager.ai.AiUnavailableException;
import com.codej.studenttaskmanager.ai.ClaudeGateway;
import com.codej.studenttaskmanager.task.Task;

import tools.jackson.databind.json.JsonMapper;

@Component
public class ClaudeAiPrioritizer implements AiPrioritizer {

    private static final Logger log = LoggerFactory.getLogger(ClaudeAiPrioritizer.class);
    private static final int MAX_DESCRIPTION = 300;

    static final String SYSTEM_PROMPT = """
            You rank a student's open tasks by how urgently they should be worked on.
            Each task has a formulaScore computed from its deadline and priority. Treat it as a strong baseline:
            move a task away from its formula position only when its title or description justifies it
            (for example, an exam outweighs a routine reading).
            Return every task id exactly once, with ranks 1..N where 1 is the most urgent.
            Give one reason per task of at most 20 words, written directly to the student.
            """;

    private final ClaudeGateway gateway;
    private final JsonMapper mapper;

    public ClaudeAiPrioritizer(ClaudeGateway gateway, JsonMapper mapper) {
        this.gateway = gateway;
        this.mapper = mapper;
    }

    @Override
    public Optional<List<AiRanking>> rerank(List<ScoredTask> baseline, LocalDate today) {
        if (baseline == null || baseline.isEmpty() || !gateway.isEnabled()) {
            return Optional.empty();
        }
        try {
            AiRankingResponse response = gateway.complete(SYSTEM_PROMPT, buildUserPrompt(baseline, today),
                    AiRankingResponse.class);
            Set<String> ids = baseline.stream().map(s -> s.task().getId()).collect(Collectors.toSet());
            List<AiRanking> rankings = response == null ? null : response.rankings();
            if (!RankingValidator.isValid(rankings, ids)) {
                log.warn("AI ranking rejected: output failed validation");
                return Optional.empty();
            }
            return Optional.of(rankings.stream().sorted(Comparator.comparingInt(AiRanking::rank)).toList());
        } catch (AiUnavailableException e) {
            log.warn("AI ranking unavailable: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private String buildUserPrompt(List<ScoredTask> baseline, LocalDate today) {
        List<Map<String, Object>> tasks = baseline.stream().map(this::toPromptTask).toList();
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("today", today.toString());
        root.put("tasks", tasks);
        return mapper.writeValueAsString(root);
    }

    private Map<String, Object> toPromptTask(ScoredTask s) {
        Task t = s.task();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("title", t.getTitle());
        m.put("course", t.getCourse());
        m.put("description", truncate(t.getDescription()));
        m.put("dueDate", t.getDueDate() == null ? null : t.getDueDate().toString());
        m.put("priority", t.getPriority() == null ? null : t.getPriority().label());
        m.put("formulaScore", s.score());
        return m;
    }

    private static String truncate(String d) {
        if (d == null) {
            return null;
        }
        return d.length() <= MAX_DESCRIPTION ? d : d.substring(0, MAX_DESCRIPTION);
    }
}
