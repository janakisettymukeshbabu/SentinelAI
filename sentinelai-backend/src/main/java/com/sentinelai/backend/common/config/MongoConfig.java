package com.sentinelai.backend.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

import java.util.Collections;

/**
 * MongoDB configuration shared by every module.
 *
 * <p>Repository auditing ({@code @EnableMongoAuditing}) is enabled on the
 * main application class, since Spring requires it there for the
 * {@code auditorAware} bean to be picked up reliably. This class is the home
 * for everything else Mongo-related: repository base-package scanning and a
 * registration point for custom type converters as modules need them (e.g.
 * a future {@code Instant <-> String} converter, or CVSS vector parsing).</p>
 */
@Configuration
@EnableMongoRepositories(basePackages = "com.sentinelai.backend")
public class MongoConfig {

    /**
     * Empty for now. Add module-specific {@code Converter<S, T>} beans here
     * (or via a list) as custom persistence mappings are needed - keeping the
     * registration centralized avoids each module wiring its own
     * {@code MongoCustomConversions} bean and conflicting with this one.
     */
    @Bean
    public MongoCustomConversions mongoCustomConversions() {
        return new MongoCustomConversions(Collections.emptyList());
    }

    @Bean
    public org.springframework.data.domain.AuditorAware<String> auditorAware() {
        return new com.sentinelai.backend.common.audit.AuditorAwareImpl();
    }
}
