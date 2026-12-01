SELECT metadata->>'source' AS source,
    metadata->>'page' AS page,
    metadata->>'chunk_index' AS chunk_index,
    length(content) AS chars,
    content
FROM vector_store
ORDER BY random()
    LIMIT 20;

SELECT metadata->>'source' AS source,
    metadata->>'version' AS version,
    count(*) AS chunks
FROM vector_store
GROUP BY 1, 2
ORDER BY 1;

SELECT metadata->>'doc_id' AS doc_id,
    metadata->>'chunk_index' AS chunk_index,
    count(*) AS copies
FROM vector_store
GROUP BY 1, 2
HAVING count(*) > 1;

TRUNCATE vector_store;

SELECT metadata->>'source_type' AS type,
       metadata->>'source_url'  AS url,
       metadata->>'fetched_at'  AS fetched_at,
       count(*) AS chunks
FROM vector_store
WHERE metadata->>'source_url' IS NOT NULL
GROUP BY 1, 2, 3;

SELECT content FROM vector_store
WHERE metadata->>'source_type' = 'html'
ORDER BY (metadata->>'chunk_index')::int
LIMIT 5;