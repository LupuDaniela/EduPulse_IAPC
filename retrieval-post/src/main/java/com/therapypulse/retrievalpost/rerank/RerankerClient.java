package com.therapypulse.retrievalpost.rerank;

import java.util.List;

public interface RerankerClient {

    List<RerankScore> score(String query, List<String> texts);
}