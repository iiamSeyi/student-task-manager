package com.codej.studenttaskmanager.priority;

import com.fasterxml.jackson.annotation.JsonValue;

public enum RankingSource {
    AI("ai"),
    RULES("rules");

    private final String value;

    RankingSource(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }
}
