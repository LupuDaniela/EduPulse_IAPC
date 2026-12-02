package com.therapypulse.retrievalpre.search;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import com.therapypulse.retrievalpre.config.RetrievalProperties;
import com.therapypulse.retrievalpre.filter.FilterExpressionMapper;
import com.therapypulse.retrievalpre.filter.MetadataFilter;

@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);

    private final VectorStore vectorStore;
    private final FilterExpressionMapper mapper;
    private final RetrievalProperties properties;

    public SearchService(VectorStore vectorStore, FilterExpressionMapper mapper, RetrievalProperties properties) {
        this.vectorStore = vectorStore;
        this.mapper = mapper;
        this.properties = properties;
    }

    public SearchResponse search(String query, Integer topK, MetadataFilter filter) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("q must not be empty");
        }
        String cleanQuery = query.strip();
        if (cleanQuery.length() > properties.maxQueryLength()) {
            throw new IllegalArgumentException("q is longer than " + properties.maxQueryLength() + " characters");
        }
        int k = topK == null ? properties.defaultTopK() : topK;
        if (k < 1 || k > properties.maxTopK()) {
            throw new IllegalArgumentException("topK must be between 1 and " + properties.maxTopK());
        }

        SearchRequest.Builder request = SearchRequest.builder()
                .query(cleanQuery)
                .topK(k)
                .similarityThreshold(properties.similarityThreshold());
        if (filter != null) {
            request.filterExpression(mapper.toExpression(filter));
        }

        String filterText = filter == null ? null : filter.describe();
        long start = System.currentTimeMillis();
        List<Document> documents = vectorStore.similaritySearch(request.build());
        long tookMs = System.currentTimeMillis() - start;

        List<SearchHit> hits = documents.stream()
                .map(d -> new SearchHit(d.getText(), d.getScore(), d.getMetadata()))
                .toList();

        log.info("Search q='{}' filter=[{}] topK={} -> {} results in {} ms",
                cleanQuery, filterText == null ? "none" : filterText, k, hits.size(), tookMs);

        return new SearchResponse(cleanQuery, filterText, k, hits.size(), tookMs, hits);
    }
}