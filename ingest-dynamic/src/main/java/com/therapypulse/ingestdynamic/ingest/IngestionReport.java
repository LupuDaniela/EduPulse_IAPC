package com.therapypulse.ingestdynamic.ingest;

import java.util.List;

public record IngestionReport(
        int total,
        int ingested,
        int updated,
        int skipped,
        int failed,
        List<SourceResult> sources) {

    public static IngestionReport of(List<SourceResult> sources) {
        return new IngestionReport(
                sources.size(),
                count(sources, IngestStatus.INGESTED),
                count(sources, IngestStatus.UPDATED),
                count(sources, IngestStatus.SKIPPED),
                count(sources, IngestStatus.FAILED),
                sources);
    }

    private static int count(List<SourceResult> files, IngestStatus status) {
        return (int) files.stream().filter(f -> f.status() == status).count();
    }
}