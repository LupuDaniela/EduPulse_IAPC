package com.therapypulse.retrievalpost.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.therapypulse.retrievalpost.eval.GoldenQuestion;

@ConfigurationProperties(prefix = "app.eval")
public record EvalProperties(List<GoldenQuestion> questions) {

    public EvalProperties {
        questions = questions == null ? List.of() : List.copyOf(questions);
    }
}