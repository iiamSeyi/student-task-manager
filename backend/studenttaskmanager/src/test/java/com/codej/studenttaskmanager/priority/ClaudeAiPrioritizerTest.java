package com.codej.studenttaskmanager.priority;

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
import com.codej.studenttaskmanager.task.Priority;
import com.codej.studenttaskmanager.task.Task;

import tools.jackson.databind.json.JsonMapper;

class ClaudeAiPrioritizerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 24);

    private ClaudeGateway gw;
    private ClaudeAiPrioritizer prioritizer;

    @BeforeEach
    void setUp() {
        gw = mock(ClaudeGateway.class);
        when(gw.isEnabled()).thenReturn(true);
        prioritizer = new ClaudeAiPrioritizer(gw, JsonMapper.builder().build());
    }

    private static ScoredTask scored(String id, String description) {
        Task t = Task.builder().id(id).ownerId("secret-owner").title("Title " + id).course("COSC412")
                .description(description).dueDate(TODAY.plusDays(2)).priority(Priority.HIGH).build();
        return new ScoredTask(t, 42.5, "reason");
    }

    private List<ScoredTask> baseline() {
        return List.of(scored("a", "desc"), scored("b", "desc"));
    }

    @Test
    void returnsAiOrderWhenValid() {
        when(gw.complete(any(), any(), eq(AiRankingResponse.class))).thenReturn(new AiRankingResponse(
                List.of(new AiRanking("a", 2, "later"), new AiRanking("b", 1, "first"))));

        Optional<List<AiRanking>> result = prioritizer.rerank(baseline(), TODAY);

        assertThat(result).isPresent();
        assertThat(result.get()).extracting(AiRanking::taskId).containsExactly("b", "a");
    }

    @Test
    void emptyWhenGatewayThrows() {
        when(gw.complete(any(), any(), eq(AiRankingResponse.class)))
                .thenThrow(new AiUnavailableException("timeout"));

        assertThat(prioritizer.rerank(baseline(), TODAY)).isEmpty();
    }

    @Test
    void emptyWhenOutputInvalid() {
        when(gw.complete(any(), any(), eq(AiRankingResponse.class))).thenReturn(
                new AiRankingResponse(List.of(new AiRanking("a", 1, "only one"))));

        assertThat(prioritizer.rerank(baseline(), TODAY)).isEmpty();
    }

    @Test
    void emptyWhenDisabledAndGatewayNotCalled() {
        when(gw.isEnabled()).thenReturn(false);

        assertThat(prioritizer.rerank(baseline(), TODAY)).isEmpty();
        verify(gw, never()).complete(any(), any(), any());
    }

    @Test
    void emptyBaselineDoesNotCallGateway() {
        assertThat(prioritizer.rerank(List.of(), TODAY)).isEmpty();
        verify(gw, never()).complete(any(), any(), any());
    }

    @Test
    void promptHasMinimalFieldsAndTruncatesDescription() {
        when(gw.complete(any(), any(), eq(AiRankingResponse.class))).thenReturn(new AiRankingResponse(
                List.of(new AiRanking("a", 1, "x"))));

        prioritizer.rerank(List.of(scored("a", "x".repeat(1000))), TODAY);

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(gw).complete(any(), prompt.capture(), eq(AiRankingResponse.class));
        assertThat(prompt.getValue())
                .contains("\"a\"", "Title a", "2026-11-24", "42.5")
                .contains("x".repeat(300))
                .doesNotContain("x".repeat(301))
                .doesNotContain("ownerId")
                .doesNotContain("secret-owner");
    }
}
