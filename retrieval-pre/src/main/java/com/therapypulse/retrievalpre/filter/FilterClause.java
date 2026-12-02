package com.therapypulse.retrievalpre.filter;

import java.util.List;
import java.util.stream.Collectors;

public record FilterClause(String field, FilterOperator operator, List<Object> values) {

    public FilterClause {
        values = List.copyOf(values);
    }

    public Object value() {
        return values.get(0);
    }

    public String describe() {
        String shown = values.stream().map(String::valueOf).collect(Collectors.joining("|"));
        return field + " " + operator.token() + " " + shown;
    }
}