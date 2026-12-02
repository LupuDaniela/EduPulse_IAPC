package com.therapypulse.retrievalpre.filter;

import java.util.List;

public class InvalidFilterException extends RuntimeException {

    private final List<String> errors;

    public InvalidFilterException(List<String> errors) {
        super("Invalid filter: " + String.join("; ", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> errors() {
        return errors;
    }
}