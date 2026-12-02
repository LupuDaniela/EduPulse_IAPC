package com.therapypulse.retrievalpre.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import com.therapypulse.retrievalpre.config.RetrievalProperties;
import com.therapypulse.retrievalpre.filter.FilterExpressionMapper;
import com.therapypulse.retrievalpre.filter.FilterParser;
import com.therapypulse.retrievalpre.filter.MetadataFilter;

class SearchServiceTest {

    private VectorStore vectorStore;
    private SearchService service;

    @BeforeEach
    void setUp() {
        vectorStore = mock(VectorStore.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(
                Document.builder().text("CBT is a first-line treatment.").metadata(Map.of("source_type", "PDF", "page", 12)).score(0.82).build()));
        service = new SearchService(vectorStore, new FilterExpressionMapper(), new RetrievalProperties(5, 20, 0.0, 1000));
    }

    private SearchRequest captured() {
        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(captor.capture());
        return captor.getValue();
    }

    @Test
    void searchWithoutFilterUsesStandardFlow() {
        SearchResponse response = service.search("anxiety treatment", null, null);

        SearchRequest request = captured();
        assertThat(request.getFilterExpression()).isNull();
        assertThat(request.getTopK()).isEqualTo(5);
        assertThat(response.filter()).isNull();
        assertThat(response.count()).isEqualTo(1);
        assertThat(response.results().get(0).metadata()).containsEntry("page", 12);
    }

    @Test
    void searchWithFilterSendsExpressionToVectorStore() {
        MetadataFilter filter = new FilterParser().parse(List.of("source_type:eq:PDF", "page:gte:10"), "and").orElseThrow();

        SearchResponse response = service.search("anxiety treatment", 3, filter);

        SearchRequest request = captured();
        assertThat(request.getFilterExpression()).isNotNull();
        assertThat(request.getTopK()).isEqualTo(3);
        assertThat(response.filter()).isEqualTo("source_type eq PDF AND page gte 10");
    }

    @Test
    void rejectsEmptyQuery() {
        assertThatThrownBy(() -> service.search("   ", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("q must not be empty");
        verify(vectorStore, never()).similaritySearch(any(SearchRequest.class));
    }

    @Test
    void rejectsTopKOutOfRange() {
        assertThatThrownBy(() -> service.search("anxiety", 500, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("topK must be between 1 and 20");
    }
}