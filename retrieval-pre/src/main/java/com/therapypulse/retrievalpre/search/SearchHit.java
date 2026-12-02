package com.therapypulse.retrievalpre.search;

import java.util.Map;

public record SearchHit(String content, Double score, Map<String, Object> metadata) {
}