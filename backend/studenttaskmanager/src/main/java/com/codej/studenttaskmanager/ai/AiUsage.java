package com.codej.studenttaskmanager.ai;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** One day's AI call count for one key; MongoDB deletes it once expiresAt has passed. */
@Document("ai_usage")
public record AiUsage(@Id String id, long count, @Indexed(expireAfter = "0s") Instant expiresAt) {
}
