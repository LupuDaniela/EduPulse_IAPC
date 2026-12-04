package com.therapypulse.retrievalpost.eval;

import java.util.List;
import java.util.Locale;

public final class EvalMetrics {

    private EvalMetrics() {
    }

    public static int countMatches(String content, List<String> keywords) {
        if (content == null || keywords == null) {
            return 0;
        }
        String text = content.toLowerCase(Locale.ROOT);
        return (int) keywords.stream()
                .filter(k -> k != null && !k.isBlank())
                .map(k -> k.toLowerCase(Locale.ROOT))
                .distinct()
                .filter(text::contains)
                .count();
    }

    public static boolean isRelevant(String content, List<String> keywords, int minMatches) {
        return countMatches(content, keywords) >= Math.max(1, minMatches);
    }

    public static int firstRelevantRank(List<String> contents, List<String> keywords, int minMatches) {
        for (int i = 0; i < contents.size(); i++) {
            if (isRelevant(contents.get(i), keywords, minMatches)) {
                return i + 1;
            }
        }
        return 0;
    }

    public static double recallAtK(int firstRelevantRank, int k) {
        return firstRelevantRank > 0 && firstRelevantRank <= k ? 1.0 : 0.0;
    }

    public static double reciprocalRank(int firstRelevantRank, int k) {
        return firstRelevantRank > 0 && firstRelevantRank <= k ? 1.0 / firstRelevantRank : 0.0;
    }

    public static double mean(List<Double> values) {
        return values.isEmpty() ? 0.0 : values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    public static double round(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    public static String preview(String content) {
        if (content == null) {
            return "";
        }
        String flat = content.replaceAll("\\s+", " ").strip();
        return flat.length() > 120 ? flat.substring(0, 120) + "..." : flat;
    }
}