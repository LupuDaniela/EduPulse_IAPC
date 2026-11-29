package com.therapypulse.ingeststatic.ingest;

public record FileResult(
        String source,
        String docId,
        IngestStatus status,
        int version,
        int chunkCount,
        String message) {

    public static FileResult failed(String source, String message) {
        return new FileResult(source, null, IngestStatus.FAILED, 0, 0, message);
    }
}