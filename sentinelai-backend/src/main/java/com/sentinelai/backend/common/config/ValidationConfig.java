package com.sentinelai.backend.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

/**
 * Enables method-level Bean Validation (constraints on parameters/return
 * values of {@code @Validated}-annotated service/controller classes), on top
 * of the request-body validation Spring MVC already does via {@code @Valid}.
 *
 * <p>Lets modules validate, e.g., a repository/service method parameter with
 * {@code @NotBlank}/{@link com.sentinelai.backend.common.annotation.ValidEnum}
 * without needing a wrapping DTO for internal calls.</p>
 */
@Configuration
public class ValidationConfig {

    @Bean
    public MethodValidationPostProcessor methodValidationPostProcessor() {
        return new MethodValidationPostProcessor();
    }
}
