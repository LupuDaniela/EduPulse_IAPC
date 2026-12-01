package com.therapypulse.ingestdynamic.fetch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.therapypulse.ingestdynamic.support.LocalServer;

class UrlFetcherTest {

    private LocalServer server;
    private final UrlFetcher fetcher = new UrlFetcher(5, 1000, true);

    @BeforeEach
    void setUp() throws Exception {
        server = new LocalServer()
                .serve("/ok", 200, "text/html; charset=utf-8", "<p>hello</p>")
                .serve("/missing", 404, "text/html", "not found")
                .serve("/big", 200, "text/plain", "x".repeat(2000));
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void okPageIsFetchedWithContentTypeAndDate() {
        FetchedResource resource = fetcher.fetch(server.url("/ok"));
        assertThat(new String(resource.body(), StandardCharsets.UTF_8)).isEqualTo("<p>hello</p>");
        assertThat(resource.contentType()).startsWith("text/html");
        assertThat(resource.fetchedAt()).isNotNull();
    }

    @Test
    void notFoundGivesClearError() {
        assertThatThrownBy(() -> fetcher.fetch(server.url("/missing")))
                .isInstanceOf(FetchException.class)
                .hasMessageContaining("HTTP 404");
    }

    @Test
    void tooLargeResponseIsRejected() {
        assertThatThrownBy(() -> fetcher.fetch(server.url("/big")))
                .isInstanceOf(FetchException.class)
                .hasMessageContaining("too large");
    }

    @Test
    void plainHttpIsRejectedByDefault() {
        UrlFetcher httpsOnly = new UrlFetcher(5, 1000, false);
        assertThatThrownBy(() -> httpsOnly.fetch(server.url("/ok")))
                .isInstanceOf(FetchException.class)
                .hasMessageContaining("Only HTTPS");
    }

    @Test
    void invalidUrlGivesClearError() {
        assertThatThrownBy(() -> fetcher.fetch("not a url"))
                .isInstanceOf(FetchException.class)
                .hasMessageContaining("Invalid URL");
    }
}