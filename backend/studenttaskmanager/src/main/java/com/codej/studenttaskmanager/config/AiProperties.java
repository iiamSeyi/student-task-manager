package com.codej.studenttaskmanager.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ai")
public record AiProperties(boolean enabled, String apiKey, String model, int timeoutSeconds) {
}
