package com.therapypulse.retrievalpost.search;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import com.therapypulse.retrievalpost.config.RerankProperties;
import com.therapypulse.retrievalpost.rerank.Candidate;
import com.therapypulse.retrievalpost.rerank.RerankOutcome;
import com.therapypulse.retrievalpost.rerank.Reranker;

@Service
public class PostSearchService {

    private static final Logger log = LoggerFactory.getLogger(PostSearchService.class);

    private final VectorStore vectorStore;
    private final Reranker reranker;
    private final RerankProperties properties;

    public PostSearchService(VectorStore vectorStore, Reranker reranker, RerankProperties properties) {
        this.vectorStore = vectorStore;
        this.reranker = reranker;
        this.properties = properties;
    }

    public PostSearchResponse search(String query, Integer topK, Integer candidates, boolean rerank) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("q must not be empty");
        }
        String cleanQuery = query.strip();
        if (cleanQuery.length() > properties.maxQueryLength()) {
            throw new IllegalArgumentException("q is longer than " + properties.maxQueryLength() + " characters");
        }
        int n = candidates == null ? properties.candidates() : candidates;
        int k = topK == null ? properties.topK() : topK;
        if (n < 1 || n > properties.maxCandidates()) {
            throw new IllegalArgumentException("candidates must be between 1 and " + properties.maxCandidates());
        }
        if (k < 1 || k > n) {
            throw new IllegalArgumentException("topK must be between 1 and candidates (" + n + ")");
        }

        long start = System.currentTimeMillis();
        List<Document> documents = vectorStore.similaritySearch(SearchRequest.builder().query(cleanQuery).topK(n).build());
        long retrieveMs = System.currentTimeMillis() - start;

        List<Candidate> found = Candidates.from(documents);
        RerankOutcome outcome = rerank
                ? reranker.rerank(cleanQuery, found, k)
                : reranker.keepOrder(found, k, "rerank=false");

        log.info("Search q='{}' candidates={} found={} topK={} reranked={} retrieveMs={} rerankMs={}",
                cleanQuery, n, found.size(), k, outcome.reranked(), retrieveMs, outcome.rerankMs());

        return new PostSearchResponse(cleanQuery, n, found.size(), k, outcome.reranked(), outcome.fallbackReason(),
                properties.model(), retrieveMs, outcome.rerankMs(), outcome.hits());
    }
}