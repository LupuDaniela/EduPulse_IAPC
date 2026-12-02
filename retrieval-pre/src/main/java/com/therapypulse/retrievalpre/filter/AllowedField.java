package com.therapypulse.retrievalpre.filter;

import java.util.Set;

public record AllowedField(String name, FieldType type, Set<FilterOperator> operators, Set<String> choices) {

    public AllowedField {
        operators = Set.copyOf(operators);
        choices = choices == null ? Set.of() : Set.copyOf(choices);
    }
}