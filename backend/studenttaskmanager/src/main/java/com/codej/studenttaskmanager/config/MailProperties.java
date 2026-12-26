package com.codej.studenttaskmanager.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Email is off unless both the API key and the sender address are set. */
@ConfigurationProperties(prefix = "taskmanager.mail")
public record MailProperties(
        @DefaultValue("https://api.brevo.com/v3/smtp/email") String apiUrl,
        String apiKey,
        String sender,
        @DefaultValue("http://localhost:5173") String appUrl,
        String jobSecret,
        @DefaultValue("250") int dailyLimitTotal) {
}
