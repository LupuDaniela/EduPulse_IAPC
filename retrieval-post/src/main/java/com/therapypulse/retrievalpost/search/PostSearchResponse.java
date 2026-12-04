package com.therapypulse.retrievalpost.search;

import java.util.List;

import com.therapypulse.retrievalpost.rerank.RankedHit;

public record PostSearchResponse(String query, int candidatesRequested, int candidatesFound, int topK,
                                 boolean reranked, String fallbackReason, String model,
                                 long retrieveMs, long rerankMs, List<RankedHit> results) {
}