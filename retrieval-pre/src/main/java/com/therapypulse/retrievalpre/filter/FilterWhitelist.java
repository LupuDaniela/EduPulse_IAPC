package com.therapypulse.retrievalpre.filter;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class FilterWhitelist {

    private static final Set<FilterOperator> TEXT_OPS =
            EnumSet.of(FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN, FilterOperator.NIN);
    private static final Set<FilterOperator> NUMBER_OPS = EnumSet.allOf(FilterOperator.class);

    private static final Map<String, AllowedField> FIELDS = new LinkedHashMap<>();

    static {
        add(new AllowedField("doc_id", FieldType.TEXT, TEXT_OPS, null));
        add(new AllowedField("source", FieldType.TEXT, TEXT_OPS, null));
        add(new AllowedField("source_url", FieldType.TEXT, TEXT_OPS, null));
        add(new AllowedField("source_type", FieldType.CHOICE, TEXT_OPS, Set.of("PDF", "HTML", "MARKDOWN", "TEXT")));
        add(new AllowedField("version", FieldType.INTEGER, NUMBER_OPS, null));
        add(new AllowedField("page", FieldType.INTEGER, NUMBER_OPS, null));
    }

    private FilterWhitelist() {
    }

    private static void add(AllowedField field) {
        FIELDS.put(field.name(), field);
    }

    public static Optional<AllowedField> find(String name) {
        return Optional.ofNullable(FIELDS.get(name));
    }

    public static List<String> fieldNames() {
        return List.copyOf(FIELDS.keySet());
    }

    public static Map<String, Object> describe() {
        Map<String, Object> result = new LinkedHashMap<>();
        for (AllowedField field : FIELDS.values()) {
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("type", field.type().name().toLowerCase());
            info.put("operators", Arrays.stream(FilterOperator.values())
                    .filter(field.operators()::contains)
                    .map(FilterOperator::token)
                    .toList());
            if (!field.choices().isEmpty()) {
                info.put("values", field.choices().stream().sorted().toList());
            }
            result.put(field.name(), info);
        }
        return result;
    }
}