package com.finpilot.ai.tools;

import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Interprets the AI's free-text "period" argument (e.g. "week"/"month") into
 * a concrete date range. A REST API would take explicit start/end dates -
 * this fuzzy parsing is specific to how the AI phrases requests, so it lives
 * here rather than in a service.
 */
final class PeriodResolver {

    private PeriodResolver() {
    }

    record Range(LocalDate start, LocalDate end) {
    }

    static Range resolve(String period) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        return switch (normalize(period)) {
            case "week" -> new Range(today.minusDays(6), today);
            case "year" -> new Range(today.withDayOfYear(1), today);
            default -> new Range(today.withDayOfMonth(1), today);
        };
    }

    static int daysIn(String period) {
        return switch (normalize(period)) {
            case "week" -> 7;
            case "year" -> 365;
            default -> 30;
        };
    }

    private static String normalize(String period) {
        return period == null ? "month" : period.trim().toLowerCase();
    }
}
