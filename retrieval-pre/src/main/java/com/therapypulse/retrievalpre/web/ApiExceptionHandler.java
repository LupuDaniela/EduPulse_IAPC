package com.therapypulse.retrievalpre.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.therapypulse.retrievalpre.filter.FilterWhitelist;
import com.therapypulse.retrievalpre.filter.InvalidFilterException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(InvalidFilterException.class)
    public ResponseEntity<Map<String, Object>> invalidFilter(InvalidFilterException e) {
        log.warn("Rejected filter: {}", e.errors());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Invalid filter");
        body.put("details", e.errors());
        body.put("validFields", FilterWhitelist.describe());
        body.put("validLogic", List.of("and", "or"));
        body.put("example", "/search?q=anxiety&filter=source_type:eq:PDF&filter=page:gte:10&logic=and");
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> badRequest(IllegalArgumentException e) {
        log.warn("Bad search request: {}", e.getMessage());
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> missingParam(MissingServletRequestParameterException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "Missing required parameter '" + e.getParameterName() + "'"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> typeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "Parameter '" + e.getName() + "' has the wrong type"));
    }
}