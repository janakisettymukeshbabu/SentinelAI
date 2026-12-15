package com.sentinelai.backend.common.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Binds {@code app.cors.*} from application.yml so allowed origins can differ
 * per environment (local Vite dev server vs. deployed frontend) without a
 * code change.
 */
@Component
@ConfigurationProperties(prefix = "app.cors")
@Getter
@Setter
public class CorsProperties {

    private List<String> allowedOrigins;
    private List<String> allowedMethods;
    private String allowedHeaders = "*";
    private boolean allowCredentials = true;
    private long maxAge = 3600;
}
