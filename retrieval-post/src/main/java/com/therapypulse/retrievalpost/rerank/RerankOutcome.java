package com.therapypulse.retrievalpost.rerank;

import java.util.List;

public record RerankOutcome(List<RankedHit> hits, boolean reranked, String fallbackReason, long rerankMs) {

    public RerankOutcome {
        hits = List.copyOf(hits);
    }
}