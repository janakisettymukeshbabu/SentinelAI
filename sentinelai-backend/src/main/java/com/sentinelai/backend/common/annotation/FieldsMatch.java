package com.sentinelai.backend.common.annotation;

import com.sentinelai.backend.common.validation.FieldsMatchValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Class-level constraint asserting two properties hold equal values, e.g.
 * {@code password}/{@code confirmPassword} on {@code ResetPasswordRequest}.
 * Reusable by any future module with the same "confirm this value" pattern
 * (change-password, change-email, etc.) instead of hand-rolling the check in
 * each service method.
 *
 * <pre>
 * {@code @FieldsMatch(first = "password", second = "confirmPassword", message = "Passwords do not match")}
 * public class ResetPasswordRequest { ... }
 * </pre>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = FieldsMatchValidator.class)
public @interface FieldsMatch {

    String first();

    String second();

    String message() default "fields do not match";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
