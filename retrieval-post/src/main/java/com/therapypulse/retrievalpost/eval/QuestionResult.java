package com.therapypulse.retrievalpost.eval;

public record QuestionResult(String id, String question, int baselineRank, int rerankedRank,
                             long rerankMs, boolean reranked, String baselineTop, String rerankedTop) {
}