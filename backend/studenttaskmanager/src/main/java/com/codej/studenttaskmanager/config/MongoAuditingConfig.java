package com.codej.studenttaskmanager.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

/**
 * Kept separate from the application class on purpose: @EnableMongoAuditing on the
 * @SpringBootApplication class is applied to every test slice and breaks @WebMvcTest
 * (no mongoMappingContext). Scanned @Configuration classes are excluded from slices.
 */
@Configuration
@EnableMongoAuditing
public class MongoAuditingConfig {
}
