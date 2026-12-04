package com.therapypulse.retrievalpost.web;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.therapypulse.retrievalpost.config.RerankProperties;
import com.therapypulse.retrievalpost.eval.EvalReport;
import com.therapypulse.retrievalpost.eval.EvalService;
import com.therapypulse.retrievalpost.search.PostSearchResponse;
import com.therapypulse.retrievalpost.search.PostSearchService;

@RestController
public class RerankController {

    private final PostSearchService searchService;
    private final EvalService evalService;
    private final RerankProperties properties;

    public RerankController(PostSearchService searchService, EvalService evalService, RerankProperties properties) {
        this.searchService = searchService;
        this.evalService = evalService;
        this.properties = properties;
    }

    @GetMapping("/search")
    public PostSearchResponse search(
            @RequestParam("q") String query,
            @RequestParam(value = "topK", required = false) Integer topK,
            @RequestParam(value = "candidates", required = false) Integer candidates,
            @RequestParam(value = "rerank", defaultValue = "true") boolean rerank) {
        return searchService.search(query, topK, candidates, rerank);
    }

    @GetMapping("/eval")
    public EvalReport eval() {
        return evalService.run();
    }

    @GetMapping("/rerank/info")
    public Map<String, Object> info() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("enabled", properties.enabled());
        info.put("model", properties.model());
        info.put("modelRevision", properties.modelRevision());
        info.put("candidates", properties.candidates());
        info.put("topK", properties.topK());
        info.put("timeoutMs", properties.timeoutMs());
        return info;
    }
}