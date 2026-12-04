package com.therapypulse.retrievalpost.rerank;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.therapypulse.retrievalpost.config.RerankProperties;

class RerankerTest {

    private static RerankProperties props(boolean enabled) {
        return new RerankProperties(enabled, "http://reranker", "BAAI/bge-reranker-base", "rev", 20, 5, 50, 5000, 1000);
    }

    private static List<Candidate> candidates(int n) {
        List<Candidate> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new Candidate(i + 1, "text " + i, 0.9 - i * 0.01, Map.of("page", i)));
        }
        return list;
    }

    private static RerankerClient lastIsBest() {
        return (query, texts) -> {
            List<RerankScore> scores = new ArrayList<>();
            for (int i = 0; i < texts.size(); i++) {
                scores.add(new RerankScore(i, i / 100.0));
            }
            Collections.shuffle(scores);
            return scores;
        };
    }

    @Test
    void reranksTwentyCandidatesDownToFive() {
        RerankOutcome outcome = new Reranker(lastIsBest(), props(true)).rerank("q", candidates(20), 5);

        assertThat(outcome.reranked()).isTrue();
        assertThat(outcome.fallbackReason()).isNull();
        assertThat(outcome.hits()).hasSize(5);
        assertThat(outcome.hits()).extracting(RankedHit::originalRank).containsExactly(20, 19, 18, 17, 16);
        assertThat(outcome.hits()).extracting(RankedHit::rank).containsExactly(1, 2, 3, 4, 5);
        assertThat(outcome.hits().get(0).rerankScore()).isEqualTo(0.19);
    }

    @Test
    void keepsOriginalOrderWhenRerankerFails() {
        RerankerClient failing = (query, texts) -> {
            throw new RerankException("connection refused");
        };

        RerankOutcome outcome = new Reranker(failing, props(true)).rerank("q", candidates(20), 5);

        assertThat(outcome.reranked()).isFalse();
        assertThat(outcome.fallbackReason()).contains("connection refused");
        assertThat(outcome.hits()).extracting(RankedHit::originalRank).containsExactly(1, 2, 3, 4, 5);
    }

    @Test
    void keepsOriginalOrderOnInvalidResponse() {
        RerankerClient broken = (query, texts) -> List.of(new RerankScore(0, 1.0), new RerankScore(99, 0.5));

        RerankOutcome outcome = new Reranker(broken, props(true)).rerank("q", candidates(2), 5);

        assertThat(outcome.reranked()).isFalse();
        assertThat(outcome.fallbackReason()).contains("invalid index");
        assertThat(outcome.hits()).hasSize(2);
    }

    @Test
    void disabledRerankerSkipsTheCall() {
        RerankerClient mustNotBeCalled = (query, texts) -> {
            throw new AssertionError("reranker should not be called");
        };

        RerankOutcome outcome = new Reranker(mustNotBeCalled, props(false)).rerank("q", candidates(20), 5);

        assertThat(outcome.reranked()).isFalse();
        assertThat(outcome.fallbackReason()).isEqualTo("reranker disabled");
        assertThat(outcome.hits()).hasSize(5);
    }

    @Test
    void handlesFewerCandidatesThanTopKAndEmptyInput() {
        Reranker reranker = new Reranker(lastIsBest(), props(true));

        assertThat(reranker.rerank("q", candidates(3), 5).hits()).hasSize(3);
        assertThat(reranker.rerank("q", List.of(), 5).hits()).isEmpty();
    }
}