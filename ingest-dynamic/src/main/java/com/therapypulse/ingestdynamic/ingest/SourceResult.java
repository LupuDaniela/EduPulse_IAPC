package com.therapypulse.ingestdynamic.ingest;

public record SourceResult(
        String url,
        String docId,
        IngestStatus status,
        String sourceType,
        int version,
        int chunkCount,
        String fetchedAt,
        String message) {

    public static SourceResult failed(String url, String message) {
        return new SourceResult(url, null, IngestStatus.FAILED, null, 0, 0, null, message);
    }
}