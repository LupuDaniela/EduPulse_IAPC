package com.therapypulse.retrievalpre.filter;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum FilterOperator {
    EQ("eq", false),
    NE("ne", false),
    GT("gt", false),
    GTE("gte", false),
    LT("lt", false),
    LTE("lte", false),
    IN("in", true),
    NIN("nin", true);

    private final String token;
    private final boolean multiValue;

    FilterOperator(String token, boolean multiValue) {
        this.token = token;
        this.multiValue = multiValue;
    }

    public String token() {
        return token;
    }

    public boolean multiValue() {
        return multiValue;
    }

    public static Optional<FilterOperator> fromToken(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String token = raw.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(op -> op.token.equals(token)).findFirst();
    }
}