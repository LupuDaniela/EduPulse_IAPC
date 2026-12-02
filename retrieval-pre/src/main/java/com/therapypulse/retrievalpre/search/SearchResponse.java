package com.therapypulse.retrievalpre.search;

import java.util.List;

public record SearchResponse(String query, String filter, int topK, int count, long tookMs, List<SearchHit> results) {
}