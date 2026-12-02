package com.therapypulse.retrievalpre.filter;

import java.util.Locale;
import java.util.Optional;

public enum LogicalOperator {
    AND,
    OR;

    public static Optional<LogicalOperator> fromParam(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.of(AND);
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "and" -> Optional.of(AND);
            case "or" -> Optional.of(OR);
            default -> Optional.empty();
        };
    }
}