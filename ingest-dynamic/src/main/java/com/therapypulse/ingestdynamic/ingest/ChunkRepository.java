package com.therapypulse.ingestdynamic.ingest;

import java.util.List;
import java.util.Optional;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ChunkRepository {

    private final JdbcTemplate jdbc;
    private final VectorStore vectorStore;

    public ChunkRepository(JdbcTemplate jdbc, VectorStore vectorStore) {
        this.jdbc = jdbc;
        this.vectorStore = vectorStore;
    }

    public Optional<StoredDocument> findStored(String docId) {
        List<StoredDocument> rows = jdbc.query("""
                SELECT metadata->>'checksum' AS checksum, (metadata->>'version')::int AS version
                FROM vector_store
                WHERE metadata->>'doc_id' = ?
                ORDER BY version DESC
                LIMIT 1
                """,
                (rs, rowNum) -> new StoredDocument(rs.getString("checksum"), rs.getInt("version")),
                docId);
        return rows.stream().findFirst();
    }

    @Transactional
    public int replace(String docId, List<Document> documents) {
        int deleted = jdbc.update("DELETE FROM vector_store WHERE metadata->>'doc_id' = ?", docId);
        vectorStore.add(documents);
        return deleted;
    }

    public int countChunks(String docId) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM vector_store WHERE metadata->>'doc_id' = ?", Integer.class, docId);
        return count == null ? 0 : count;
    }
}