package com.therapypulse.retrievalpost.eval;

import java.util.List;

public record GoldenQuestion(String id, String question, List<String> keywords, int minMatches) {

    public GoldenQuestion {
        keywords = keywords == null ? List.of() : List.copyOf(keywords);
        minMatches = Math.max(1, minMatches);
    }
}