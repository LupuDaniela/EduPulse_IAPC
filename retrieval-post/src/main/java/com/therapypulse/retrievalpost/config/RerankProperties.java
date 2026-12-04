package com.therapypulse.retrievalpost.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rerank")
public record RerankProperties(
        boolean enabled,
        String baseUrl,
        String model,
        String modelRevision,
        int candidates,
        int topK,
        int maxCandidates,
        int timeoutMs,
        int maxQueryLength) {

    public RerankProperties {
        if (topK < 1) {
            throw new IllegalArgumentException("app.rerank.top-k must be 1 or higher");
        }
        if (candidates < topK) {
            throw new IllegalArgumentException("app.rerank.candidates must be at least top-k");
        }
        if (maxCandidates < candidates) {
            throw new IllegalArgumentException("app.rerank.max-candidates must be at least candidates");
        }
        if (timeoutMs < 100) {
            throw new IllegalArgumentException("app.rerank.timeout-ms must be 100 or higher");
        }
        if (maxQueryLength < 1) {
            throw new IllegalArgumentException("app.rerank.max-query-length must be 1 or higher");
        }
        if (enabled && (baseUrl == null || baseUrl.isBlank())) {
            throw new IllegalArgumentException("app.rerank.base-url is required when the reranker is enabled");
        }
    }
}