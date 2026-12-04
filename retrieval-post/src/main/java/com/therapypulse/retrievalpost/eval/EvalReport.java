package com.therapypulse.retrievalpost.eval;

import java.util.List;

public record EvalReport(String model, String modelRevision, int candidates, int topK, int questions,
                         double baselineRecallAtK, double rerankedRecallAtK,
                         double baselineMrr, double rerankedMrr,
                         double candidateRecallAtN, double avgRerankMs, long maxRerankMs,
                         int fallbacks, List<QuestionResult> details) {
}