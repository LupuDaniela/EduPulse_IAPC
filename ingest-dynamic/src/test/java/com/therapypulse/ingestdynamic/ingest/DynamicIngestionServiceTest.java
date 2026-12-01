package com.therapypulse.ingestdynamic.ingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;

import com.therapypulse.ingestdynamic.chunk.StructureAwareChunker;
import com.therapypulse.ingestdynamic.extract.ContentExtractor;
import com.therapypulse.ingestdynamic.fetch.UrlFetcher;
import com.therapypulse.ingestdynamic.parse.PdfParser;
import com.therapypulse.ingestdynamic.support.LocalServer;
import com.therapypulse.ingestdynamic.support.TestContent;
import com.therapypulse.ingestdynamic.util.Hashing;

class DynamicIngestionServiceTest {

    private LocalServer server;
    private ChunkRepository repository;
    private DynamicIngestionService service;

    @BeforeEach
    void setUp() throws Exception {
        server = new LocalServer()
                .serve("/page", 200, "text/html; charset=utf-8", TestContent.HTML_PAGE)
                .serve("/guide.pdf", 200, "application/pdf",
                        TestContent.pdf(List.of("Generalized anxiety disorder.", "Treatment includes therapy.")))
                .serve("/README.md", 200, "text/plain; charset=utf-8", TestContent.MARKDOWN)
                .serve("/missing", 404, "text/html", "not found");
        repository = mock(ChunkRepository.class);
        when(repository.findStored(anyString())).thenReturn(Optional.empty());
        service = new DynamicIngestionService(
                new UrlFetcher(5, 1_000_000, true),
                new ContentExtractor(new PdfParser()),
                new StructureAwareChunker(300, 50),
                repository);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @SuppressWarnings("unchecked")
    private List<Document> stored(String url) {
        ArgumentCaptor<List<Document>> captor = ArgumentCaptor.forClass(List.class);
        verify(repository).replace(eq(Hashing.docId(url)), captor.capture());
        return captor.getValue();
    }

    @Test
    void pagePdfAndRepoDocsAreIngestedAndFailureDoesNotStopTheBatch() {
        IngestionReport report = service.ingestAll(List.of(
                server.url("/page"), server.url("/missing"), server.url("/guide.pdf"), server.url("/README.md")));

        assertThat(report.total()).isEqualTo(4);
        assertThat(report.ingested()).isEqualTo(3);
        assertThat(report.failed()).isEqualTo(1);
        assertThat(report.sources()).extracting(SourceResult::sourceType)
                .containsExactly("html", null, "pdf", "markdown");
        assertThat(report.sources().get(1).message()).contains("HTTP 404");
        verify(repository, times(3)).replace(anyString(), anyList());
    }

    @Test
    void metadataHasSourceUrlFetchDateAndType() {
        String url = server.url("/page");
        service.ingestAll(List.of(url));

        List<Document> documents = stored(url);
        assertThat(documents).isNotEmpty();
        for (int i = 0; i < documents.size(); i++) {
            Map<String, Object> metadata = documents.get(i).getMetadata();
            assertThat(metadata).containsKeys("doc_id", "version", "source", "page", "chunk_index", "checksum",
                    "source_url", "fetched_at", "source_type");
            assertThat(metadata.get("source_url")).isEqualTo(url);
            assertThat(metadata.get("source_type")).isEqualTo("html");
            assertThat(metadata.get("chunk_index")).isEqualTo(i);
            assertThat(metadata.get("fetched_at").toString()).matches("\\d{4}-\\d{2}-\\d{2}T.*Z");
        }
    }

    @Test
    void storedTextHasNoBoilerplate() {
        String url = server.url("/page");
        service.ingestAll(List.of(url));
        String all = String.join(" ", stored(url).stream().map(Document::getText).toList());
        assertThat(all).contains("Depression is a common mental disorder");
        assertThat(all).doesNotContain("Accept cookies").doesNotContain("Copyright");
    }

    @Test
    void unchangedSourceIsSkipped() {
        String url = server.url("/README.md");
        service.ingestAll(List.of(url));
        String checksum = (String) stored(url).get(0).getMetadata().get("checksum");

        ChunkRepository secondRepository = mock(ChunkRepository.class);
        when(secondRepository.findStored(Hashing.docId(url))).thenReturn(Optional.of(new StoredDocument(checksum, 1)));
        DynamicIngestionService second = new DynamicIngestionService(new UrlFetcher(5, 1_000_000, true),
                new ContentExtractor(new PdfParser()), new StructureAwareChunker(300, 50), secondRepository);

        IngestionReport report = second.ingestAll(List.of(url));

        assertThat(report.skipped()).isEqualTo(1);
        verify(secondRepository, never()).replace(anyString(), anyList());
    }

    @Test
    void duplicateUrlsInOneRequestAreIngestedOnce() {
        String url = server.url("/README.md");
        IngestionReport report = service.ingestAll(List.of(url, url, " " + url + " "));
        assertThat(report.total()).isEqualTo(1);
    }

    @Test
    void emptyRequestIsRejected() {
        assertThatThrownBy(() -> service.ingestAll(List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one URL");
    }
}