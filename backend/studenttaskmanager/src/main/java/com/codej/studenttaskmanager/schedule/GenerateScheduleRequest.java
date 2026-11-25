package com.codej.studenttaskmanager.schedule;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** {@code hoursPerDay} null means the default of 2. */
public record GenerateScheduleRequest(@Min(1) @Max(8) Integer hoursPerDay) {
}
