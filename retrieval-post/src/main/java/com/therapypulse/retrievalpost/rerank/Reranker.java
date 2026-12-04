package com.therapypulse.retrievalpost.rerank;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.therapypulse.retrievalpost.config.RerankProperties;

@Service
public class Reranker {

    private static final Logger log = LoggerFactory.getLogger(Reranker.class);

    private final RerankerClient client;
    private final RerankProperties properties;

    public Reranker(RerankerClient client, RerankProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    public RerankOutcome rerank(String query, List<Candidate> candidates, int topK) {
        if (candidates.isEmpty()) {
            return new RerankOutcome(List.of(), false, "no candidates", 0);
        }
        if (!properties.enabled()) {
            return keepOrder(candidates, topK, "reranker disabled");
        }

        long start = System.currentTimeMillis();
        try {
            List<RerankScore> scores = client.score(query, candidates.stream().map(Candidate::content).toList());
            validate(scores, candidates.size());

            List<RerankScore> sorted = new ArrayList<>(scores);
            sorted.sort(Comparator.comparingDouble(RerankScore::score).reversed()
                    .thenComparingInt(RerankScore::index));

            List<RankedHit> hits = new ArrayList<>();
            for (int i = 0; i < Math.min(topK, sorted.size()); i++) {
                RerankScore score = sorted.get(i);
                Candidate c = candidates.get(score.index());
                hits.add(new RankedHit(i + 1, c.rank(), c.content(), c.vectorScore(), score.score(), c.metadata()));
            }
            long tookMs = System.currentTimeMillis() - start;
            log.info("Reranked {} candidates to {} with {} in {} ms", candidates.size(), hits.size(), properties.model(), tookMs);
            return new RerankOutcome(hits, true, null, tookMs);
        } catch (RuntimeException e) {
            long tookMs = System.currentTimeMillis() - start;
            log.warn("Reranker failed after {} ms, keeping the original order: {}", tookMs, e.getMessage());
            RerankOutcome fallback = keepOrder(candidates, topK, "reranker failed: " + e.getMessage());
            return new RerankOutcome(fallback.hits(), false, fallback.fallbackReason(), tookMs);
        }
    }

    public RerankOutcome keepOrder(List<Candidate> candidates, int topK, String reason) {
        List<RankedHit> hits = new ArrayList<>();
        for (int i = 0; i < Math.min(topK, candidates.size()); i++) {
            Candidate c = candidates.get(i);
            hits.add(new RankedHit(i + 1, c.rank(), c.content(), c.vectorScore(), null, c.metadata()));
        }
        return new RerankOutcome(hits, false, reason, 0);
    }

    private static void validate(List<RerankScore> scores, int expected) {
        if (scores == null || scores.size() != expected) {
            throw new RerankException("expected " + expected + " scores, got " + (scores == null ? 0 : scores.size()));
        }
        Set<Integer> seen = new HashSet<>();
        for (RerankScore score : scores) {
            if (score.index() < 0 || score.index() >= expected || !seen.add(score.index())) {
                throw new RerankException("invalid index " + score.index() + " in reranker response");
            }
            if (Double.isNaN(score.score()) || Double.isInfinite(score.score())) {
                throw new RerankException("invalid score for index " + score.index());
            }
        }
    }
}