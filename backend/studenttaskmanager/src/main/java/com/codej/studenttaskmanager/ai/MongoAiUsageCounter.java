package com.codej.studenttaskmanager.ai;

import java.time.Instant;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/** Kept in MongoDB, not memory: free hosting restarts the app when idle, which would reset the limits. */
@Component
public class MongoAiUsageCounter implements AiUsageCounter {

    private final MongoOperations mongo;

    public MongoAiUsageCounter(MongoOperations mongo) {
        this.mongo = mongo;
    }

    @Override
    public long increment(String key, Instant expiresAt) {
        try {
            return upsert(key, expiresAt);
        } catch (DuplicateKeyException e) {
            // Two first calls raced to insert the same key; it exists now, so this one updates it.
            return upsert(key, expiresAt);
        }
    }

    private long upsert(String key, Instant expiresAt) {
        AiUsage usage = mongo.findAndModify(Query.query(Criteria.where("_id").is(key)),
                new Update().inc("count", 1).setOnInsert("expiresAt", expiresAt),
                FindAndModifyOptions.options().upsert(true).returnNew(true), AiUsage.class);
        return usage.count();
    }
}
