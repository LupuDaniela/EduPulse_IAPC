package com.therapypulse.ingeststatic.ingest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.DefaultContentFormatter;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import com.therapypulse.ingeststatic.chunk.StructureAwareChunker;
import com.therapypulse.ingeststatic.chunk.TextChunk;
import com.therapypulse.ingeststatic.config.IngestionProperties;
import com.therapypulse.ingeststatic.model.ChunkMetadata;
import com.therapypulse.ingeststatic.parse.PageText;
import com.therapypulse.ingeststatic.parse.PdfParseException;
import com.therapypulse.ingeststatic.parse.PdfParser;
import com.therapypulse.ingeststatic.util.Checksums;
import com.therapypulse.ingeststatic.util.DocumentIds;

@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private static final DefaultContentFormatter EMBED_FORMAT = DefaultContentFormatter.builder()
            .withExcludedEmbedMetadataKeys(
                    ChunkMetadata.DOC_ID, ChunkMetadata.VERSION, ChunkMetadata.CHUNK_INDEX, ChunkMetadata.CHECKSUM)
            .build();

    private final IngestionProperties properties;
    private final PdfParser parser;
    private final StructureAwareChunker chunker;
    private final ChunkRepository repository;

    public IngestionService(IngestionProperties properties, PdfParser parser,
                            StructureAwareChunker chunker, ChunkRepository repository) {
        this.properties = properties;
        this.parser = parser;
        this.chunker = chunker;
        this.repository = repository;
    }

    public IngestionReport ingestAll() {
        Path resources = Path.of(properties.resourcesDir());
        if (!Files.isDirectory(resources)) {
            throw new IllegalStateException("Resources folder not found: " + resources.toAbsolutePath());
        }
        List<Path> pdfs = findPdfs(resources);
        log.info("Starting ingestion: {} PDF files in {}", pdfs.size(), resources.toAbsolutePath());
        List<FileResult> results = pdfs.stream().map(pdf -> ingestSafely(resources, pdf)).toList();
        IngestionReport report = IngestionReport.of(results);
        log.info("Ingestion finished: total={}, ingested={}, updated={}, skipped={}, failed={}",
                report.total(), report.ingested(), report.updated(), report.skipped(), report.failed());
        return report;
    }

    public FileResult ingestFile(Path resources, Path file) {
        String source = DocumentIds.relativeSource(resources, file);
        String docId = DocumentIds.docId(resources, file);
        String checksum = Checksums.sha256(file);

        Optional<StoredDocument> stored = repository.findStored(docId);
        if (stored.isPresent() && stored.get().checksum().equals(checksum)) {
            log.info("Skipped {} (unchanged, version {})", source, stored.get().version());
            return new FileResult(source, docId, IngestStatus.SKIPPED, stored.get().version(), 0, "unchanged");
        }

        int version = stored.map(s -> s.version() + 1).orElse(1);
        List<PageText> pages = parser.parse(file);
        List<TextChunk> chunks = chunker.chunk(pages);
        if (chunks.isEmpty()) {
            throw new PdfParseException("No chunks produced for " + source);
        }
        List<Document> documents = chunks.stream()
                .map(chunk -> toDocument(chunk, docId, version, source, checksum))
                .toList();

        repository.replace(docId, documents);

        IngestStatus status = stored.isPresent() ? IngestStatus.UPDATED : IngestStatus.INGESTED;
        log.info("{} {}: doc_id={}, version={}, pages={}, chunks={}",
                status, source, docId, version, pages.size(), documents.size());
        return new FileResult(source, docId, status, version, documents.size(), null);
    }

    private FileResult ingestSafely(Path resources, Path file) {
        String source = file.getFileName().toString();
        try {
            return ingestFile(resources, file);
        } catch (RuntimeException e) {
            log.error("Failed to ingest {}: {}", source, e.getMessage(), e);
            return FileResult.failed(source, e.getMessage());
        }
    }

    private Document toDocument(TextChunk chunk, String docId, int version, String source, String checksum) {
        ChunkMetadata metadata = new ChunkMetadata(docId, version, source, chunk.page(), chunk.chunkIndex(), checksum);
        String id = UUID.nameUUIDFromBytes(
                (docId + ":" + version + ":" + chunk.chunkIndex()).getBytes(StandardCharsets.UTF_8)).toString();
        Document document = Document.builder()
                .id(id)
                .text(chunk.text())
                .metadata(new HashMap<>(metadata.toMap()))
                .build();
        document.setContentFormatter(EMBED_FORMAT);
        return document;
    }

    private static List<Path> findPdfs(Path resources) {
        try (Stream<Path> files = Files.walk(resources)) {
            return files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not list " + resources, e);
        }
    }
}