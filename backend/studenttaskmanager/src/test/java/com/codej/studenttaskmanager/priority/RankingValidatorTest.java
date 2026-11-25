package com.codej.studenttaskmanager.priority;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class RankingValidatorTest {

    private static final Set<String> IDS = Set.of("a", "b", "c");

    private static AiRanking r(String id, int rank) {
        return new AiRanking(id, rank, "because");
    }

    @Test
    void validWhenEveryIdOnceWithRanksOneToN() {
        assertThat(RankingValidator.isValid(List.of(r("a", 1), r("b", 2), r("c", 3)), IDS)).isTrue();
    }

    @Test
    void invalidWhenIdMissing() {
        assertThat(RankingValidator.isValid(List.of(r("a", 1), r("b", 2)), IDS)).isFalse();
    }

    @Test
    void invalidWhenIdDuplicated() {
        assertThat(RankingValidator.isValid(List.of(r("a", 1), r("a", 2), r("b", 3)), IDS)).isFalse();
    }

    @Test
    void invalidWhenIdUnknown() {
        assertThat(RankingValidator.isValid(List.of(r("a", 1), r("b", 2), r("z", 3)), IDS)).isFalse();
    }

    @Test
    void invalidWhenRanksDuplicated() {
        assertThat(RankingValidator.isValid(List.of(r("a", 1), r("b", 1), r("c", 3)), IDS)).isFalse();
    }

    @Test
    void invalidWhenRanksStartAtZero() {
        assertThat(RankingValidator.isValid(List.of(r("a", 0), r("b", 1), r("c", 2)), IDS)).isFalse();
    }

    @Test
    void invalidWhenReasonBlank() {
        assertThat(RankingValidator.isValid(
                List.of(r("a", 1), new AiRanking("b", 2, "  "), r("c", 3)), IDS)).isFalse();
    }

    @Test
    void invalidWhenReasonTooLong() {
        assertThat(RankingValidator.isValid(
                List.of(r("a", 1), new AiRanking("b", 2, "x".repeat(201)), r("c", 3)), IDS)).isFalse();
    }

    @Test
    void invalidWhenNull() {
        assertThat(RankingValidator.isValid(null, IDS)).isFalse();
    }
}
