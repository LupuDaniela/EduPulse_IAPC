package com.therapypulse.retrievalpost.eval;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import com.therapypulse.retrievalpost.config.EvalProperties;
import com.therapypulse.retrievalpost.config.RerankProperties;
import com.therapypulse.retrievalpost.rerank.Candidate;
import com.therapypulse.retrievalpost.rerank.RankedHit;
import com.therapypulse.retrievalpost.rerank.RerankOutcome;
import com.therapypulse.retrievalpost.rerank.Reranker;
import com.therapypulse.retrievalpost.search.Candidates;

@Service
public class EvalService {

    private static final Logger log = LoggerFactory.getLogger(EvalService.class);

    private final VectorStore vectorStore;
    private final Reranker reranker;
    private final RerankProperties properties;
    private final EvalProperties eval;

    public EvalService(VectorStore vectorStore, Reranker reranker, RerankProperties properties, EvalProperties eval) {
        this.vectorStore = vectorStore;
        this.reranker = reranker;
        this.properties = properties;
        this.eval = eval;
    }

    public EvalReport run() {
        if (eval.questions().isEmpty()) {
            throw new IllegalArgumentException("The golden set is empty, check eval/golden-set.yml");
        }
        int n = properties.candidates();
        int k = properties.topK();

        List<QuestionResult> details = new ArrayList<>();
        List<Double> baseRecall = new ArrayList<>();
        List<Double> rerankRecall = new ArrayList<>();
        List<Double> baseRr = new ArrayList<>();
        List<Double> rerankRr = new ArrayList<>();
        List<Double> candidateRecall = new ArrayList<>();
        long totalMs = 0;
        long maxMs = 0;
        int fallbacks = 0;

        for (GoldenQuestion q : eval.questions()) {
            List<Candidate> candidates = Candidates.from(
                    vectorStore.similaritySearch(SearchRequest.builder().query(q.question()).topK(n).build()));
            RerankOutcome outcome = reranker.rerank(q.question(), candidates, n);

            List<String> baseContents = candidates.stream().map(Candidate::content).toList();
            List<String> rerankContents = outcome.hits().stream().map(RankedHit::content).toList();
            int baseRank = EvalMetrics.firstRelevantRank(baseContents, q.keywords(), q.minMatches());
            int rerankRank = EvalMetrics.firstRelevantRank(rerankContents, q.keywords(), q.minMatches());

            baseRecall.add(EvalMetrics.recallAtK(baseRank, k));
            rerankRecall.add(EvalMetrics.recallAtK(rerankRank, k));
            baseRr.add(EvalMetrics.reciprocalRank(baseRank, k));
            rerankRr.add(EvalMetrics.reciprocalRank(rerankRank, k));
            candidateRecall.add(baseRank > 0 ? 1.0 : 0.0);

            totalMs += outcome.rerankMs();
            maxMs = Math.max(maxMs, outcome.rerankMs());
            if (!outcome.reranked()) {
                fallbacks++;
            }
            details.add(new QuestionResult(q.id(), q.question(), baseRank, rerankRank, outcome.rerankMs(), outcome.reranked(),
                    baseContents.isEmpty() ? "" : EvalMetrics.preview(baseContents.get(0)),
                    rerankContents.isEmpty() ? "" : EvalMetrics.preview(rerankContents.get(0))));
        }

        EvalReport report = new EvalReport(properties.model(), properties.modelRevision(), n, k, details.size(),
                EvalMetrics.round(EvalMetrics.mean(baseRecall)), EvalMetrics.round(EvalMetrics.mean(rerankRecall)),
                EvalMetrics.round(EvalMetrics.mean(baseRr)), EvalMetrics.round(EvalMetrics.mean(rerankRr)),
                EvalMetrics.round(EvalMetrics.mean(candidateRecall)),
                EvalMetrics.round((double) totalMs / details.size()), maxMs, fallbacks, details);

        log.info("Eval on {} questions: recall@{} {} -> {}, MRR {} -> {}, avg rerank {} ms, fallbacks {}",
                report.questions(), k, report.baselineRecallAtK(), report.rerankedRecallAtK(),
                report.baselineMrr(), report.rerankedMrr(), report.avgRerankMs(), fallbacks);
        return report;
    }
}