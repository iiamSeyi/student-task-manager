package com.codej.studenttaskmanager.schedule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.codej.studenttaskmanager.ai.AiUnavailableException;
import com.codej.studenttaskmanager.ai.ClaudeGateway;
import com.codej.studenttaskmanager.priority.RankedTask;
import com.codej.studenttaskmanager.task.Priority;
import com.codej.studenttaskmanager.task.Task;

import tools.jackson.databind.json.JsonMapper;

class ClaudeAiSchedulerTest {

    private static final LocalDate START = LocalDate.of(2026, 11, 24);

    private ClaudeGateway gw;
    private ClaudeAiScheduler scheduler;

    @BeforeEach
    void setUp() {
        gw = mock(ClaudeGateway.class);
        when(gw.isEnabled()).thenReturn(true);
        scheduler = new ClaudeAiScheduler(gw, JsonMapper.builder().build());
    }

    private static List<RankedTask> ranked() {
        Task a = Task.builder().id("a").title("Real Title").course("COSC412").description("d")
                .dueDate(START.plusDays(3)).priority(Priority.HIGH).build();
        return List.of(new RankedTask(a, 1, 50.0, "r"));
    }

    private void respond(AiSession... sessions) {
        when(gw.complete(any(), any(), eq(AiScheduleResponse.class)))
                .thenReturn(new AiScheduleResponse(List.of(sessions)));
    }

    @Test
    void validOutputUsesTaskTitles() {
        respond(new AiSession("2026-11-24", "a", "18:00", 60, "Study"));

        Optional<List<StudySession>> result = scheduler.plan(ranked(), START, 2);

        assertThat(result).isPresent();
        assertThat(result.get()).containsExactly(
                new StudySession("a", "Real Title", START, "18:00", 60, SessionType.STUDY));
    }

    @Test
    void gatewayFailureIsEmpty() {
        when(gw.complete(any(), any(), eq(AiScheduleResponse.class))).thenThrow(new AiUnavailableException("boom"));

        assertThat(scheduler.plan(ranked(), START, 2)).isEmpty();
    }

    @Test
    void unknownTypeIsEmpty() {
        respond(new AiSession("2026-11-24", "a", "18:00", 60, "Nap"));

        assertThat(scheduler.plan(ranked(), START, 2)).isEmpty();
    }

    @Test
    void malformedDateIsEmpty() {
        respond(new AiSession("tomorrow", "a", "18:00", 60, "Study"));

        assertThat(scheduler.plan(ranked(), START, 2)).isEmpty();
    }

    @Test
    void invalidScheduleIsEmpty() {
        respond(new AiSession("2026-11-24", "a", "06:00", 60, "Study"));

        assertThat(scheduler.plan(ranked(), START, 2)).isEmpty();
    }

    @Test
    void emptyRankedSkipsGateway() {
        assertThat(scheduler.plan(List.of(), START, 2)).isEmpty();

        verify(gw, never()).complete(any(), any(), any());
    }

    @Test
    void disabledGatewaySkipsCall() {
        when(gw.isEnabled()).thenReturn(false);

        assertThat(scheduler.plan(ranked(), START, 2)).isEmpty();

        verify(gw, never()).complete(any(), any(), any());
    }

    @Test
    void promptIncludesSevenDatesAndHoursPerDay() {
        respond(new AiSession("2026-11-24", "a", "18:00", 60, "Study"));

        scheduler.plan(ranked(), START, 3);

        ArgumentCaptor<String> user = ArgumentCaptor.forClass(String.class);
        verify(gw).complete(any(), user.capture(), eq(AiScheduleResponse.class));
        for (int i = 0; i < 7; i++) {
            assertThat(user.getValue()).contains("\"" + START.plusDays(i) + "\"");
        }
        assertThat(user.getValue()).contains("\"hoursPerDay\":3").contains("\"rank\":1");
    }
}
