package com.therapypulse.ingestdynamic.model;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public record ChunkMetadata(
        String docId,
        int version,
        String source,
        int page,
        int chunkIndex,
        String checksum,
        String sourceUrl,
        String fetchedAt,
        String sourceType) {

    public static final String DOC_ID = "doc_id";
    public static final String VERSION = "version";
    public static final String SOURCE = "source";
    public static final String PAGE = "page";
    public static final String CHUNK_INDEX = "chunk_index";
    public static final String CHECKSUM = "checksum";
    public static final String SOURCE_URL = "source_url";
    public static final String FETCHED_AT = "fetched_at";
    public static final String SOURCE_TYPE = "source_type";

    private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");

    public ChunkMetadata {
        requireText(docId, DOC_ID);
        requireText(source, SOURCE);
        requireText(sourceUrl, SOURCE_URL);
        requireText(fetchedAt, FETCHED_AT);
        requireText(sourceType, SOURCE_TYPE);
        if (version < 1) {
            throw new IllegalArgumentException("version must be 1 or higher");
        }
        if (page < 1) {
            throw new IllegalArgumentException("page must be 1 or higher");
        }
        if (chunkIndex < 0) {
            throw new IllegalArgumentException("chunk_index must be 0 or higher");
        }
        if (checksum == null || !SHA256.matcher(checksum).matches()) {
            throw new IllegalArgumentException("checksum must be a SHA-256 hex string");
        }
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put(DOC_ID, docId);
        map.put(VERSION, version);
        map.put(SOURCE, source);
        map.put(PAGE, page);
        map.put(CHUNK_INDEX, chunkIndex);
        map.put(CHECKSUM, checksum);
        map.put(SOURCE_URL, sourceUrl);
        map.put(FETCHED_AT, fetchedAt);
        map.put(SOURCE_TYPE, sourceType);
        return map;
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be empty");
        }
    }
}