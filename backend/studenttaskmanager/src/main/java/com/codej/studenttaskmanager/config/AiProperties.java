package com.codej.studenttaskmanager.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Namespaced under "taskmanager.ai" (not "ai") on purpose: Spring's relaxed binding maps
 * environment variables onto properties, so a generic prefix would let unrelated machine-wide
 * variables such as AI_API_KEY silently override the Anthropic key read from .env.
 */
@ConfigurationProperties(prefix = "taskmanager.ai")
public record AiProperties(boolean enabled, String apiKey, String model, int timeoutSeconds,
        @DefaultValue("20") int dailyLimitPerUser, @DefaultValue("100") int dailyLimitTotal) {
}
