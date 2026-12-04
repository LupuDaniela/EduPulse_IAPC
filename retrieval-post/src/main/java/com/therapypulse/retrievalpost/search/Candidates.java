package com.therapypulse.retrievalpost.search;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.document.Document;

import com.therapypulse.retrievalpost.rerank.Candidate;

public final class Candidates {

    private Candidates() {
    }

    public static List<Candidate> from(List<Document> documents) {
        List<Candidate> result = new ArrayList<>();
        for (int i = 0; i < documents.size(); i++) {
            Document d = documents.get(i);
            result.add(new Candidate(i + 1, d.getText(), d.getScore(), d.getMetadata()));
        }
        return result;
    }
}