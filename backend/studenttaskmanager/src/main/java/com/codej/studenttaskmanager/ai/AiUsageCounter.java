package com.codej.studenttaskmanager.ai;

import java.time.Instant;

/** Counts AI calls per key. Increments must be atomic and survive a restart. */
@FunctionalInterface
public interface AiUsageCounter {

    /** Adds one to the count for the key and returns the new count. */
    long increment(String key, Instant expiresAt);
}
