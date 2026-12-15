package com.sentinelai.backend.common.validation;

import com.sentinelai.backend.common.annotation.ValidEnum;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Arrays;
import java.util.stream.Collectors;

public class EnumValueValidator implements ConstraintValidator<ValidEnum, String> {

    private Enum<?>[] enumValues;
    private boolean caseSensitive;

    @Override
    public void initialize(ValidEnum annotation) {
        this.enumValues = annotation.enumClass().getEnumConstants();
        this.caseSensitive = annotation.caseSensitive();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            // Let @NotNull handle presence; this validator only checks membership.
            return true;
        }
        if (enumValues == null) {
            return false;
        }
        for (Enum<?> candidate : enumValues) {
            if (caseSensitive ? candidate.name().equals(value) : candidate.name().equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    private String allowedValues() {
        return Arrays.stream(enumValues).map(Enum::name).collect(Collectors.joining(", "));
    }
}
