package com.therapypulse.ingestdynamic.ingest;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.DefaultContentFormatter;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import com.therapypulse.ingestdynamic.chunk.StructureAwareChunker;
import com.therapypulse.ingestdynamic.chunk.TextChunk;
import com.therapypulse.ingestdynamic.extract.ContentExtractor;
import com.therapypulse.ingestdynamic.extract.ExtractedContent;
import com.therapypulse.ingestdynamic.fetch.FetchException;
import com.therapypulse.ingestdynamic.fetch.FetchedResource;
import com.therapypulse.ingestdynamic.fetch.UrlFetcher;
import com.therapypulse.ingestdynamic.model.ChunkMetadata;
import com.therapypulse.ingestdynamic.parse.PageText;
import com.therapypulse.ingestdynamic.util.Hashing;

@Service
public class DynamicIngestionService {

    private static final Logger log = LoggerFactory.getLogger(DynamicIngestionService.class);

    private static final int MAX_URLS = 50;

    private static final DefaultContentFormatter EMBED_FORMAT = DefaultContentFormatter.builder()
            .withExcludedEmbedMetadataKeys(
                    ChunkMetadata.DOC_ID, ChunkMetadata.VERSION, ChunkMetadata.CHUNK_INDEX, ChunkMetadata.CHECKSUM,
                    ChunkMetadata.SOURCE_URL, ChunkMetadata.FETCHED_AT, ChunkMetadata.SOURCE_TYPE)
            .build();

    private final UrlFetcher fetcher;
    private final ContentExtractor extractor;
    private final StructureAwareChunker chunker;
    private final ChunkRepository repository;

    public DynamicIngestionService(UrlFetcher fetcher, ContentExtractor extractor,
                                   StructureAwareChunker chunker, ChunkRepository repository) {
        this.fetcher = fetcher;
        this.extractor = extractor;
        this.chunker = chunker;
        this.repository = repository;
    }

    public IngestionReport ingestAll(List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            throw new IllegalArgumentException("Request must contain at least one URL in 'urls'");
        }
        if (urls.size() > MAX_URLS) {
            throw new IllegalArgumentException("Too many URLs: " + urls.size() + " (max " + MAX_URLS + ")");
        }
        List<String> unique = urls.stream()
                .filter(u -> u != null && !u.isBlank())
                .map(String::strip)
                .collect(Collectors.toCollection(LinkedHashSet::new))
                .stream().toList();
        log.info("Starting internet ingestion: {} URLs", unique.size());
        List<SourceResult> results = unique.stream().map(this::ingestSafely).toList();
        IngestionReport report = IngestionReport.of(results);
        log.info("Internet ingestion finished: total={}, ingested={}, updated={}, skipped={}, failed={}",
                report.total(), report.ingested(), report.updated(), report.skipped(), report.failed());
        return report;
    }

    public SourceResult ingestUrl(String url) {
        FetchedResource resource = fetcher.fetch(url);
        ExtractedContent content = extractor.extract(resource);
        String sourceType = content.type().name().toLowerCase();
        String fetchedAt = resource.fetchedAt().toString();
        String docId = Hashing.docId(url);
        String checksum = Hashing.sha256(content.pages().stream().map(PageText::text).collect(Collectors.joining("\n")));

        Optional<StoredDocument> stored = repository.findStored(docId);
        if (stored.isPresent() && stored.get().checksum().equals(checksum)) {
            log.info("Skipped {} (unchanged, version {})", url, stored.get().version());
            return new SourceResult(url, docId, IngestStatus.SKIPPED, sourceType, stored.get().version(), 0, fetchedAt, "unchanged");
        }

        int version = stored.map(s -> s.version() + 1).orElse(1);
        List<TextChunk> chunks = chunker.chunk(content.pages());
        if (chunks.isEmpty()) {
            throw new FetchException("No chunks produced for " + url);
        }
        List<Document> documents = chunks.stream()
                .map(chunk -> toDocument(chunk, new ChunkMetadata(docId, version, url, chunk.page(),
                        chunk.chunkIndex(), checksum, url, fetchedAt, sourceType)))
                .toList();

        repository.replace(docId, documents);

        IngestStatus status = stored.isPresent() ? IngestStatus.UPDATED : IngestStatus.INGESTED;
        log.info("{} {}: type={}, doc_id={}, version={}, chunks={}", status, url, sourceType, docId, version, documents.size());
        return new SourceResult(url, docId, status, sourceType, version, documents.size(), fetchedAt, null);
    }

    private SourceResult ingestSafely(String url) {
        try {
            return ingestUrl(url);
        } catch (RuntimeException e) {
            log.error("Failed to ingest {}: {}", url, e.getMessage());
            return SourceResult.failed(url, e.getMessage());
        }
    }

    private Document toDocument(TextChunk chunk, ChunkMetadata metadata) {
        String id = UUID.nameUUIDFromBytes((metadata.docId() + ":" + metadata.version() + ":" + chunk.chunkIndex())
                .getBytes(StandardCharsets.UTF_8)).toString();
        Document document = Document.builder()
                .id(id)
                .text(chunk.text())
                .metadata(metadata.toMap())
                .build();
        document.setContentFormatter(EMBED_FORMAT);
        return document;
    }
}