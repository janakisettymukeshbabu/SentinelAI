package com.sentinelai.backend.common.util;

/**
 * Small null-safe string helpers. Named {@code StringUtils} deliberately
 * mirrors the common Apache Commons/Spring utility naming so it reads
 * naturally at call sites; import explicitly by fully-qualified name if a
 * module also needs Spring's own {@code StringUtils} in the same file.
 */
public final class StringUtils {

    private StringUtils() {
        // utility class
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static boolean isNotBlank(String value) {
        return !isBlank(value);
    }

    public static String defaultIfBlank(String value, String fallback) {
        return isBlank(value) ? fallback : value;
    }

    public static String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    /**
     * Normalizes free-text search input: trims and lower-cases, so module
     * repositories can build case-insensitive regex/text-index queries
     * consistently (matches the {@code search} query param already used by
     * the frontend's list endpoints).
     */
    public static String normalizeSearchTerm(String value) {
        return isBlank(value) ? null : value.trim().toLowerCase();
    }
}
