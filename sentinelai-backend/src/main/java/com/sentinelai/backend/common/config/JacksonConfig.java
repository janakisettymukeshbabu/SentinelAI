package com.sentinelai.backend.common.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Fine-tunes the auto-configured Jackson {@code ObjectMapper} beyond what
 * {@code application.yml: spring.jackson.*} covers.
 *
 * <p>{@code Instant} fields on {@link com.sentinelai.backend.common.audit.BaseEntity}
 * (createdAt/updatedAt) serialize as ISO-8601 strings (e.g.
 * {@code "2026-07-10T14:32:00Z"}) which is what the frontend's TypeScript
 * types and date-parsing utilities expect - never as epoch timestamps.</p>
 */
@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return builder -> builder
                .modules(new JavaTimeModule())
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .featuresToDisable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .featuresToEnable(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL);
    }
}
