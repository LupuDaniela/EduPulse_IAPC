package com.therapypulse.retrievalpre.filter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

public class FilterParser {

    public static final int MAX_CLAUSES = 10;
    public static final int MAX_VALUES_PER_CLAUSE = 20;
    public static final int MAX_VALUE_LENGTH = 500;

    public Optional<MetadataFilter> parse(List<String> rawClauses, String rawLogic) {
        List<String> clauses = rawClauses == null ? List.of()
                : rawClauses.stream().filter(c -> c != null && !c.isBlank()).toList();
        if (clauses.isEmpty()) {
            return Optional.empty();
        }

        List<String> errors = new ArrayList<>();

        Optional<LogicalOperator> logic = LogicalOperator.fromParam(rawLogic);
        if (logic.isEmpty()) {
            errors.add("logic must be 'and' or 'or', got '" + shorten(rawLogic) + "'");
        }
        if (clauses.size() > MAX_CLAUSES) {
            errors.add("At most " + MAX_CLAUSES + " filters are allowed, got " + clauses.size());
        }

        List<FilterClause> parsed = new ArrayList<>();
        for (String clause : clauses) {
            parseClause(clause.trim(), errors).ifPresent(parsed::add);
        }

        if (!errors.isEmpty()) {
            throw new InvalidFilterException(errors);
        }
        return Optional.of(new MetadataFilter(logic.get(), parsed));
    }

    private Optional<FilterClause> parseClause(String clause, List<String> errors) {
        String[] parts = clause.split(":", 3);
        if (parts.length < 3) {
            errors.add("Filter '" + shorten(clause) + "' must look like field:operator:value");
            return Optional.empty();
        }

        String fieldName = parts[0].trim().toLowerCase(Locale.ROOT);
        Optional<AllowedField> field = FilterWhitelist.find(fieldName);
        if (field.isEmpty()) {
            errors.add("Unknown field '" + shorten(parts[0].trim()) + "'. Valid fields: "
                    + String.join(", ", FilterWhitelist.fieldNames()));
            return Optional.empty();
        }

        Optional<FilterOperator> operator = FilterOperator.fromToken(parts[1]);
        if (operator.isEmpty()) {
            errors.add("Unknown operator '" + shorten(parts[1].trim()) + "' in filter on '" + fieldName + "'");
            return Optional.empty();
        }
        if (!field.get().operators().contains(operator.get())) {
            errors.add("Operator '" + operator.get().token() + "' is not allowed for field '" + fieldName
                    + "' (allowed: " + allowedOperators(field.get()) + ")");
            return Optional.empty();
        }

        String rawValue = parts[2].trim();
        if (rawValue.isEmpty()) {
            errors.add("Filter on '" + fieldName + "' has no value");
            return Optional.empty();
        }
        if (rawValue.length() > MAX_VALUE_LENGTH) {
            errors.add("Value for '" + fieldName + "' is longer than " + MAX_VALUE_LENGTH + " characters");
            return Optional.empty();
        }

        List<String> rawValues = operator.get().multiValue()
                ? List.of(rawValue.split("\\|")).stream().map(String::trim).filter(v -> !v.isEmpty()).toList()
                : List.of(rawValue);
        if (rawValues.isEmpty()) {
            errors.add("Filter on '" + fieldName + "' has no value");
            return Optional.empty();
        }
        if (rawValues.size() > MAX_VALUES_PER_CLAUSE) {
            errors.add("Filter on '" + fieldName + "' has more than " + MAX_VALUES_PER_CLAUSE + " values");
            return Optional.empty();
        }

        List<Object> values = new ArrayList<>();
        int errorsBefore = errors.size();
        for (String value : rawValues) {
            convert(field.get(), value, errors).ifPresent(values::add);
        }
        if (errors.size() > errorsBefore) {
            return Optional.empty();
        }
        return Optional.of(new FilterClause(fieldName, operator.get(), values));
    }

    private Optional<Object> convert(AllowedField field, String value, List<String> errors) {
        switch (field.type()) {
            case INTEGER -> {
                if (!value.matches("-?\\d{1,9}")) {
                    errors.add("Value '" + shorten(value) + "' for '" + field.name() + "' must be a whole number");
                    return Optional.empty();
                }
                return Optional.of(Integer.parseInt(value));
            }
            case CHOICE -> {
                String upper = value.toUpperCase(Locale.ROOT);
                if (!field.choices().contains(upper)) {
                    errors.add("Value '" + shorten(value) + "' for '" + field.name() + "' must be one of "
                            + field.choices().stream().sorted().collect(Collectors.joining(", ")));
                    return Optional.empty();
                }
                return Optional.of(upper);
            }
            default -> {
                if (!isSafeText(value)) {
                    errors.add("Value for '" + field.name() + "' contains characters that are not allowed (quotes, backslashes or control characters)");
                    return Optional.empty();
                }
                return Optional.of(value);
            }
        }
    }

    private static boolean isSafeText(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' || c == '\'' || c == '\\' || Character.isISOControl(c)) {
                return false;
            }
        }
        return true;
    }

    private static String allowedOperators(AllowedField field) {
        return java.util.Arrays.stream(FilterOperator.values())
                .filter(field.operators()::contains)
                .map(FilterOperator::token)
                .collect(Collectors.joining(", "));
    }

    private static String shorten(String value) {
        if (value == null) {
            return "";
        }
        String clean = value.replaceAll("\\p{Cntrl}", "?");
        return clean.length() > 60 ? clean.substring(0, 60) + "..." : clean;
    }
}