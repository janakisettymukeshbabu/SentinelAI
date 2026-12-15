package com.sentinelai.backend.common.annotation;

import com.sentinelai.backend.common.validation.EnumValueValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates that a String field/parameter matches one of the names of the
 * given enum. Useful across every module because many request DTOs accept
 * frontend union-type strings (e.g. {@code AssetType}, {@code IncidentStatus})
 * as plain {@code String} rather than a Java enum, to stay lenient with the
 * exact casing/format the frontend sends.
 *
 * <p>Example:
 * <pre>
 * {@code @ValidEnum(enumClass = AssetStatus.class, message = "Invalid asset status")}
 * private String status;
 * </pre>
 */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EnumValueValidator.class)
public @interface ValidEnum {

    Class<? extends Enum<?>> enumClass();

    String message() default "must be one of the allowed values";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    boolean caseSensitive() default true;
}
