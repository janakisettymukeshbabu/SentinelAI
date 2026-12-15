package com.sentinelai.backend.user.model;

/**
 * Mirrors the frontend's {@code MfaVerification.method} literal union (see
 * {@code src/types/auth.types.ts}): {@code 'totp' | 'sms' | 'email'}.
 */
public enum MfaMethod {

    TOTP("totp"),
    SMS("sms"),
    EMAIL("email");

    private final String value;

    MfaMethod(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static MfaMethod fromValue(String value) {
        for (MfaMethod method : values()) {
            if (method.value.equalsIgnoreCase(value)) {
                return method;
            }
        }
        throw new IllegalArgumentException("Unknown MFA method: " + value);
    }
}
