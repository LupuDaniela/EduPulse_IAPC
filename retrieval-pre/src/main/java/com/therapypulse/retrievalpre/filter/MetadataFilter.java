package com.therapypulse.retrievalpre.filter;

import java.util.List;
import java.util.stream.Collectors;

public record MetadataFilter(LogicalOperator logic, List<FilterClause> clauses) {

    public MetadataFilter {
        if (clauses == null || clauses.isEmpty()) {
            throw new IllegalArgumentException("A filter needs at least one clause");
        }
        clauses = List.copyOf(clauses);
    }

    public String describe() {
        return clauses.stream().map(FilterClause::describe).collect(Collectors.joining(" " + logic.name() + " "));
    }
}