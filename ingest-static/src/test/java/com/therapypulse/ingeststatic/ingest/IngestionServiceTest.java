package com.therapypulse.ingeststatic.ingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;

import com.therapypulse.ingeststatic.chunk.StructureAwareChunker;
import com.therapypulse.ingeststatic.config.IngestionProperties;
import com.therapypulse.ingeststatic.model.ChunkMetadata;
import com.therapypulse.ingeststatic.parse.PdfParser;
import com.therapypulse.ingeststatic.support.TestPdfs;
import com.therapypulse.ingeststatic.util.Checksums;
import com.therapypulse.ingeststatic.util.DocumentIds;

class IngestionServiceTest {

    @TempDir
    Path resources;

    private ChunkRepository repository;
    private IngestionService service;

    @BeforeEach
    void setUp() {
        repository = mock(ChunkRepository.class);
        when(repository.findStored(anyString())).thenReturn(Optional.empty());
        IngestionProperties properties = new IngestionProperties(300, 50, "nomic-embed-text", resources.toString());
        service = new IngestionService(properties, new PdfParser(),
                new StructureAwareChunker(300, 50), repository);
    }

    private Path samplePdf(String name) throws Exception {
        List<String> lines = IntStream.rangeClosed(1, 30)
                .mapToObj(i -> "Guideline point " + i + " about anxiety care.")
                .collect(Collectors.toList());
        return TestPdfs.pages(resources.resolve(name), List.of(lines, lines));
    }

    @SuppressWarnings("unchecked")
    private List<Document> captureStored(String docId) {
        ArgumentCaptor<List<Document>> captor = ArgumentCaptor.forClass(List.class);
        verify(repository).replace(eq(docId), captor.capture());
        return captor.getValue();
    }

    @Test
    void newFileIsStoredWithFullMetadata() throws Exception {
        Path pdf = samplePdf("guide.pdf");
        String docId = DocumentIds.docId(resources, pdf);

        FileResult result = service.ingestFile(resources, pdf);

        assertThat(result.status()).isEqualTo(IngestStatus.INGESTED);
        assertThat(result.version()).isEqualTo(1);
        List<Document> stored = captureStored(docId);
        assertThat(stored).hasSize(result.chunkCount()).hasSizeGreaterThan(1);
        for (int i = 0; i < stored.size(); i++) {
            ChunkMetadata metadata = ChunkMetadata.fromMap(stored.get(i).getMetadata());
            assertThat(metadata.docId()).isEqualTo(docId);
            assertThat(metadata.version()).isEqualTo(1);
            assertThat(metadata.source()).isEqualTo("guide.pdf");
            assertThat(metadata.chunkIndex()).isEqualTo(i);
            assertThat(metadata.checksum()).isEqualTo(Checksums.sha256(pdf));
        }
        assertThat(stored).extracting(d -> ChunkMetadata.fromMap(d.getMetadata()).page()).contains(1, 2);
    }

    @Test
    void sameFileTwiceIsSkippedTheSecondTime() throws Exception {
        Path pdf = samplePdf("guide.pdf");
        String docId = DocumentIds.docId(resources, pdf);
        when(repository.findStored(docId)).thenReturn(Optional.of(new StoredDocument(Checksums.sha256(pdf), 1)));

        FileResult result = service.ingestFile(resources, pdf);

        assertThat(result.status()).isEqualTo(IngestStatus.SKIPPED);
        verify(repository, never()).replace(anyString(), anyList());
    }

    @Test
    void chunkIdsAreStableBetweenRuns() throws Exception {
        Path pdf = samplePdf("guide.pdf");
        String docId = DocumentIds.docId(resources, pdf);
        service.ingestFile(resources, pdf);
        List<String> firstIds = captureStored(docId).stream().map(Document::getId).toList();

        ChunkRepository secondRepository = mock(ChunkRepository.class);
        when(secondRepository.findStored(anyString())).thenReturn(Optional.empty());
        IngestionService second = new IngestionService(
                new IngestionProperties(300, 50, "nomic-embed-text", resources.toString()),
                new PdfParser(), new StructureAwareChunker(300, 50), secondRepository);
        second.ingestFile(resources, pdf);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Document>> captor = ArgumentCaptor.forClass(List.class);
        verify(secondRepository).replace(eq(docId), captor.capture());
        assertThat(captor.getValue().stream().map(Document::getId).toList()).isEqualTo(firstIds);
    }

    @Test
    void changedFileGetsNextVersion() throws Exception {
        Path pdf = samplePdf("guide.pdf");
        String docId = DocumentIds.docId(resources, pdf);
        when(repository.findStored(docId)).thenReturn(Optional.of(new StoredDocument("0".repeat(64), 1)));

        FileResult result = service.ingestFile(resources, pdf);

        assertThat(result.status()).isEqualTo(IngestStatus.UPDATED);
        assertThat(result.version()).isEqualTo(2);
        assertThat(captureStored(docId)).allSatisfy(d -> assertThat(d.getMetadata().get("version")).isEqualTo(2));
    }

    @Test
    void brokenFileDoesNotStopTheOthers() throws Exception {
        samplePdf("a-good.pdf");
        TestPdfs.corrupt(resources.resolve("b-broken.pdf"));
        Files.writeString(resources.resolve("notes.txt"), "not a pdf, ignored");

        IngestionReport report = service.ingestAll();

        assertThat(report.total()).isEqualTo(2);
        assertThat(report.ingested()).isEqualTo(1);
        assertThat(report.failed()).isEqualTo(1);
        assertThat(report.files()).filteredOn(f -> f.status() == IngestStatus.FAILED)
                .singleElement()
                .satisfies(f -> assertThat(f.source()).isEqualTo("b-broken.pdf"));
        verify(repository).replace(anyString(), any());
    }

    @Test
    void missingResourcesFolderGivesClearError() {
        IngestionService broken = new IngestionService(
                new IngestionProperties(300, 50, "nomic-embed-text", resources.resolve("nope").toString()),
                new PdfParser(), new StructureAwareChunker(300, 50), repository);
        assertThatThrownBy(broken::ingestAll)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Resources folder not found");
    }
}