package com.therapypulse.retrievalpre.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.retrieval")
public record RetrievalProperties(int defaultTopK, int maxTopK, double similarityThreshold, int maxQueryLength) {

    public RetrievalProperties {
        if (defaultTopK < 1) {
            throw new IllegalArgumentException("app.retrieval.default-top-k must be 1 or higher");
        }
        if (maxTopK < defaultTopK) {
            throw new IllegalArgumentException("app.retrieval.max-top-k must be at least default-top-k");
        }
        if (similarityThreshold < 0 || similarityThreshold > 1) {
            throw new IllegalArgumentException("app.retrieval.similarity-threshold must be between 0 and 1");
        }
        if (maxQueryLength < 1) {
            throw new IllegalArgumentException("app.retrieval.max-query-length must be 1 or higher");
        }
    }
}