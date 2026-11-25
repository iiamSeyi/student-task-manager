package com.codej.studenttaskmanager.priority;

import com.codej.studenttaskmanager.task.Task;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Caches AI rankings per user, day and exact task state, so unchanged lists never re-call the AI. */
@Component
public class RankingCache {

    private final Cache<String, PrioritizedResponse> cache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofHours(24))
            .maximumSize(1000)
            .build();

    public Optional<PrioritizedResponse> get(String key) {
        return Optional.ofNullable(cache.getIfPresent(key));
    }

    public void put(String key, PrioritizedResponse response) {
        cache.put(key, response);
    }

    public static String key(String userId, LocalDate today, List<Task> tasks) {
        String state = tasks.stream()
                .map(t -> t.getId() + ":" + t.getUpdatedAt())
                .sorted()
                .reduce("", (a, b) -> a + b + "\n");
        return userId + "|" + today + "|" + sha256(state);
    }

    private static String sha256(String s) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
