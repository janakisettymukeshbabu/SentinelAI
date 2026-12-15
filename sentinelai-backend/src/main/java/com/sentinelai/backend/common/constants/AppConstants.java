package com.sentinelai.backend.common.constants;

/**
 * Application-wide constants shared across all feature modules.
 * Keep this class free of any single module's business concepts.
 */
public final class AppConstants {

    private AppConstants() {
        // utility class
    }

    // --- Pagination ---
    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 200;

    // --- Sorting ---
    public static final String DEFAULT_SORT_FIELD = "createdAt";
    public static final String SORT_DIRECTION_DESC = "desc";
    public static final String SORT_DIRECTION_ASC = "asc";

    // --- Date/Time ---
    public static final String ISO_DATE_TIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";

    // --- Auditing ---
    public static final String SYSTEM_AUDITOR = "system";
    public static final String ANONYMOUS_AUDITOR = "anonymous";

    // --- Misc ---
    public static final String DEFAULT_LOCALE = "en_US";
    public static final String UTC_ZONE_ID = "UTC";
}
