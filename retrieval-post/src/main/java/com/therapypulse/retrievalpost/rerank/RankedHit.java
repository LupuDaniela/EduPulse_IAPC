package com.therapypulse.retrievalpost.rerank;

import java.util.Map;

public record RankedHit(int rank, int originalRank, String content, Double vectorScore, Double rerankScore,
                        Map<String, Object> metadata) {
}