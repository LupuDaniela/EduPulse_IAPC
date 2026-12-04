package com.therapypulse.retrievalpost.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

@Configuration
public class RerankConfig {

    private static final Logger log = LoggerFactory.getLogger(RerankConfig.class);

    private final RerankProperties rerank;
    private final EvalProperties eval;

    public RerankConfig(RerankProperties rerank, EvalProperties eval) {
        this.rerank = rerank;
        this.eval = eval;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logConfig() {
        log.info("Reranker config: enabled={}, model={}, revision={}, url={}, candidates={}, topK={}, timeoutMs={}, goldenQuestions={}",
                rerank.enabled(), rerank.model(), rerank.modelRevision(), rerank.baseUrl(),
                rerank.candidates(), rerank.topK(), rerank.timeoutMs(), eval.questions().size());
    }
}