package com.sentinelai.backend.common.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Builds the {@link CorsConfigurationSource} consumed by {@code SecurityConfig}.
 * Kept separate from {@code SecurityConfig} so CORS rules can be unit-tested
 * or reused (e.g. by an actuator-only filter chain) independently of the
 * authentication scaffold.
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig {

    private final CorsProperties corsProperties;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        List<String> rawOrigins = corsProperties.getAllowedOrigins();
        List<String> origins = new ArrayList<>();

        if (rawOrigins != null) {
            for (String origin : rawOrigins) {
                if (origin != null && !origin.isBlank() && !"*".equals(origin.trim())) {
                    origins.add(origin.trim());
                }
            }
        }

        if (origins.isEmpty()) {
            origins = List.of("http://localhost:5173", "http://localhost:3000");
        }

        configuration.setAllowedOrigins(origins);

        List<String> methods = corsProperties.getAllowedMethods() != null
                ? corsProperties.getAllowedMethods()
                : Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
        configuration.setAllowedMethods(methods);

        if (corsProperties.getAllowedHeaders() != null && !corsProperties.getAllowedHeaders().isBlank()) {
            if ("*".equals(corsProperties.getAllowedHeaders().trim())) {
                configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With", "Accept", "Origin"));
            } else {
                configuration.setAllowedHeaders(Arrays.asList(corsProperties.getAllowedHeaders().split(",")));
            }
        } else {
            configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With", "Accept", "Origin"));
        }

        configuration.setAllowCredentials(corsProperties.isAllowCredentials());
        configuration.setMaxAge(corsProperties.getMaxAge());

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
