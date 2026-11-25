package com.codej.studenttaskmanager.task;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Priority {
    HIGH("High", 1.0),
    MEDIUM("Medium", 0.6),
    LOW("Low", 0.2);

    private final String label;
    private final double weight;

    Priority(String label, double weight) {
        this.label = label;
        this.weight = weight;
    }

    @JsonValue
    public String label() {
        return label;
    }

    public double weight() {
        return weight;
    }

    @JsonCreator
    public static Priority fromLabel(String value) {
        for (Priority p : values()) {
            if (p.label.equalsIgnoreCase(value)) {
                return p;
            }
        }
        throw new IllegalArgumentException("Unknown priority: " + value);
    }
}
