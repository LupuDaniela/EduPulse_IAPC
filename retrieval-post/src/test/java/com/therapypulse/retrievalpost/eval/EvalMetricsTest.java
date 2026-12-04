package com.therapypulse.retrievalpost.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class EvalMetricsTest {

    @Test
    void countsDistinctMatchesCaseInsensitive() {
        assertThat(EvalMetrics.countMatches("Start Fluoxetine, an SSRI", List.of("fluoxetine", "ssri", "FLUOXETINE"))).isEqualTo(2);
        assertThat(EvalMetrics.countMatches(null, List.of("x"))).isZero();
    }

    @Test
    void titleChunkIsNotRelevantWhenTwoMatchesAreRequired() {
        List<String> keywords = List.of("depressed mood", "loss of interest", "2 weeks");
        assertThat(EvalMetrics.isRelevant("DEPRESSED MOOD", keywords, 2)).isFalse();
        assertThat(EvalMetrics.isRelevant("Depressed mood or loss of interest for at least 2 weeks", keywords, 2)).isTrue();
    }

    @Test
    void findsFirstRelevantRank() {
        List<String> contents = List.of("lithium", "dosage table", "lithium or valproate as mood stabilizer");
        assertThat(EvalMetrics.firstRelevantRank(contents, List.of("lithium", "valproate"), 2)).isEqualTo(3);
        assertThat(EvalMetrics.firstRelevantRank(contents, List.of("lithium"), 1)).isEqualTo(1);
        assertThat(EvalMetrics.firstRelevantRank(contents, List.of("dementia"), 1)).isZero();
    }

    @Test
    void computesRecallReciprocalRankAndMean() {
        assertThat(EvalMetrics.recallAtK(5, 5)).isEqualTo(1.0);
        assertThat(EvalMetrics.recallAtK(6, 5)).isZero();
        assertThat(EvalMetrics.reciprocalRank(2, 5)).isEqualTo(0.5);
        assertThat(EvalMetrics.reciprocalRank(0, 5)).isZero();
        assertThat(EvalMetrics.mean(List.of(1.0, 0.5, 0.0))).isEqualTo(0.5);
    }
}