package com.therapypulse.retrievalpost.rerank;

import java.util.Map;

public record Candidate(int rank, String content, Double vectorScore, Map<String, Object> metadata) {

    public Candidate {
        content = content == null ? "" : content;
        metadata = metadata == null ? Map.of() : metadata;
    }
}