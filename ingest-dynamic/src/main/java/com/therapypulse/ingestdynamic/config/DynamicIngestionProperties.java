package com.therapypulse.ingestdynamic.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ingest")
public record DynamicIngestionProperties(
        int chunkSize,
        int chunkOverlap,
        String embeddingModel,
        int fetchTimeoutSeconds,
        long maxDownloadBytes,
        boolean allowHttp) {

    public DynamicIngestionProperties {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("app.ingest.chunk-size must be greater than 0");
        }
        if (chunkOverlap < 0 || chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException("app.ingest.chunk-overlap must be between 0 and chunk-size - 1");
        }
        if (embeddingModel == null || embeddingModel.isBlank()) {
            throw new IllegalArgumentException("app.ingest.embedding-model must be set");
        }
        if (fetchTimeoutSeconds <= 0) {
            throw new IllegalArgumentException("app.ingest.fetch-timeout-seconds must be greater than 0");
        }
        if (maxDownloadBytes <= 0) {
            throw new IllegalArgumentException("app.ingest.max-download-bytes must be greater than 0");
        }
    }
}