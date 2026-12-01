package com.therapypulse.ingestdynamic.web;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.therapypulse.ingestdynamic.ingest.DynamicIngestionService;
import com.therapypulse.ingestdynamic.ingest.IngestionReport;

@RestController
@RequestMapping("/ingest")
public class DynamicIngestionController {

    private final DynamicIngestionService service;

    public DynamicIngestionController(DynamicIngestionService service) {
        this.service = service;
    }

    @PostMapping
    public IngestionReport ingest(@RequestBody IngestRequest request) {
        return service.ingestAll(request.urls());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleBadJson(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "Body must be JSON like {\"urls\": [\"https://...\"]}"));
    }
}