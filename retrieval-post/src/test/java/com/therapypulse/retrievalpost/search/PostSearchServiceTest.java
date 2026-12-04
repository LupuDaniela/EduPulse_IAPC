package com.therapypulse.retrievalpost.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import com.therapypulse.retrievalpost.config.RerankProperties;
import com.therapypulse.retrievalpost.rerank.RankedHit;
import com.therapypulse.retrievalpost.rerank.RerankException;
import com.therapypulse.retrievalpost.rerank.RerankScore;
import com.therapypulse.retrievalpost.rerank.Reranker;
import com.therapypulse.retrievalpost.rerank.RerankerClient;

class PostSearchServiceTest {

    private final RerankProperties props =
            new RerankProperties(true, "http://reranker", "BAAI/bge-reranker-base", "rev", 20, 5, 50, 5000, 1000);
    private VectorStore vectorStore;

    @BeforeEach
    void setUp() {
        vectorStore = mock(VectorStore.class);
        List<Document> docs = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            docs.add(Document.builder().text("chunk " + i).metadata(Map.of("page", i)).score(0.9 - i * 0.01).build());
        }
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(docs);
    }

    private PostSearchService service(RerankerClient client) {
        return new PostSearchService(vectorStore, new Reranker(client, props), props);
    }

    @Test
    void retrievesTwentyAndReturnsFiveReranked() {
        RerankerClient reversed = (query, texts) -> {
            List<RerankScore> scores = new ArrayList<>();
            for (int i = 0; i < texts.size(); i++) {
                scores.add(new RerankScore(i, i));
            }
            return scores;
        };

        PostSearchResponse response = service(reversed).search("anxiety treatment", null, null, true);

        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(captor.capture());
        assertThat(captor.getValue().getTopK()).isEqualTo(20);
        assertThat(response.reranked()).isTrue();
        assertThat(response.candidatesFound()).isEqualTo(20);
        assertThat(response.results()).hasSize(5);
        assertThat(response.results().get(0).originalRank()).isEqualTo(20);
    }

    @Test
    void rerankerFailureKeepsVectorOrder() {
        RerankerClient failing = (query, texts) -> {
            throw new RerankException("timeout");
        };

        PostSearchResponse response = service(failing).search("anxiety treatment", null, null, true);

        assertThat(response.reranked()).isFalse();
        assertThat(response.fallbackReason()).contains("timeout");
        assertThat(response.results()).extracting(RankedHit::originalRank).containsExactly(1, 2, 3, 4, 5);
    }

    @Test
    void rejectsTopKLargerThanCandidates() {
        assertThatThrownBy(() -> service((q, t) -> List.of()).search("anxiety", 10, 5, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("topK must be between 1 and candidates");
        verify(vectorStore, never()).similaritySearch(any(SearchRequest.class));
    }
}