package com.sentinelai.backend.common.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Small set of date/time helpers used by reporting, dashboard aggregation,
 * and anywhere a module needs to bucket data by day/month for charts (the
 * frontend's {@code ChartDataPoint} series).
 */
public final class DateUtils {

    private DateUtils() {
        // utility class
    }

    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    public static Instant now() {
        return Instant.now();
    }

    public static LocalDate toLocalDate(Instant instant) {
        return instant == null ? null : instant.atZone(ZoneOffset.UTC).toLocalDate();
    }

    public static Instant startOfDay(Instant instant) {
        return toLocalDate(instant).atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    public static Instant startOfToday() {
        return startOfDay(Instant.now());
    }

    public static Instant daysAgo(int days) {
        return Instant.now().minusSeconds(days * 86400L);
    }

    public static String formatDate(Instant instant) {
        return instant == null ? null : ISO_DATE.format(toLocalDate(instant));
    }

    public static boolean isBefore(Instant a, Instant b) {
        return a != null && b != null && a.isBefore(b);
    }

    public static boolean isOverdue(Instant dueDate) {
        return dueDate != null && dueDate.isBefore(Instant.now());
    }
}
