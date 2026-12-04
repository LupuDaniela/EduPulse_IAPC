package com.therapypulse.retrievalpost.rerank;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.therapypulse.retrievalpost.config.RerankProperties;

@Component
public class TeiRerankerClient implements RerankerClient {

    private final RestClient restClient;

    public TeiRerankerClient(RerankProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(properties.timeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(properties.timeoutMs()));
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(factory)
                .build();
    }

    @Override
    public List<RerankScore> score(String query, List<String> texts) {
        try {
            TeiScore[] body = restClient.post()
                    .uri("/rerank")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new TeiRequest(query, texts))
                    .retrieve()
                    .body(TeiScore[].class);
            if (body == null) {
                throw new RerankException("empty response from reranker");
            }
            return Arrays.stream(body).map(s -> new RerankScore(s.index(), s.score())).toList();
        } catch (RestClientException e) {
            throw new RerankException(e.getMessage(), e);
        }
    }

    public record TeiRequest(String query, List<String> texts) {
    }

    public record TeiScore(int index, double score) {
    }
}