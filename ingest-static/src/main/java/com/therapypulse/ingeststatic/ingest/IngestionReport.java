package com.therapypulse.ingeststatic.ingest;

import java.util.List;

public record IngestionReport(
        int total,
        int ingested,
        int updated,
        int skipped,
        int failed,
        List<FileResult> files) {

    public static IngestionReport of(List<FileResult> files) {
        return new IngestionReport(
                files.size(),
                count(files, IngestStatus.INGESTED),
                count(files, IngestStatus.UPDATED),
                count(files, IngestStatus.SKIPPED),
                count(files, IngestStatus.FAILED),
                files);
    }

    private static int count(List<FileResult> files, IngestStatus status) {
        return (int) files.stream().filter(f -> f.status() == status).count();
    }
}