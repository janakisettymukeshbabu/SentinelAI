package com.sentinelai.backend.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI is served at {@code /swagger-ui.html}, raw spec at
 * {@code /v3/api-docs} (see {@code application.yml: springdoc}).
 *
 * <p>Declares the {@code bearerAuth} security scheme now so every endpoint's
 * generated docs already show the "Authorize" lock icon; the scheme itself
 * has no effect until the Auth module actually issues/validates JWTs and
 * {@code SecurityConfig} stops permitting all requests.</p>
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI sentinelAiOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SentinelAI API")
                        .description("AI-Powered Cybersecurity Risk Assessment & Compliance Platform - Backend API")
                        .version("0.1.0")
                        .contact(new Contact().name("SentinelAI Engineering")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME_NAME, new SecurityScheme()
                                .name(BEARER_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
