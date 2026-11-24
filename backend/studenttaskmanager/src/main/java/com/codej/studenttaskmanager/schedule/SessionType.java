package com.codej.studenttaskmanager.schedule;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum SessionType {
    STUDY("Study"),
    REVIEW("Review"),
    WORK("Work");

    private final String label;

    SessionType(String label) {
        this.label = label;
    }

    @JsonValue
    public String label() {
        return label;
    }

    @JsonCreator
    public static SessionType fromLabel(String value) {
        for (SessionType type : values()) {
            if (type.label.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown session type: " + value);
    }
}
