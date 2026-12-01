package com.therapypulse.ingestdynamic.fetch;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.therapypulse.ingestdynamic.config.DynamicIngestionProperties;

@Component
public class UrlFetcher {

    private static final String USER_AGENT = "Mozilla/5.0 (compatible; TherapyPulseBot/1.0)";

    private final HttpClient client;
    private final Duration timeout;
    private final long maxBytes;
    private final boolean allowHttp;

    @Autowired
    public UrlFetcher(DynamicIngestionProperties properties) {
        this(properties.fetchTimeoutSeconds(), properties.maxDownloadBytes(), properties.allowHttp());
    }

    public UrlFetcher(int timeoutSeconds, long maxBytes, boolean allowHttp) {
        this.timeout = Duration.ofSeconds(timeoutSeconds);
        this.maxBytes = maxBytes;
        this.allowHttp = allowHttp;
        this.client = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public FetchedResource fetch(String url) {
        URI uri = parse(url);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(timeout)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/pdf,text/markdown,text/plain;q=0.9,*/*;q=0.5")
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream body = response.body()) {
                if (response.statusCode() != 200) {
                    throw new FetchException("HTTP " + response.statusCode() + " for " + url);
                }
                byte[] bytes = body.readNBytes((int) Math.min(Integer.MAX_VALUE - 8, maxBytes + 1));
                if (bytes.length > maxBytes) {
                    throw new FetchException("Response too large for " + url + " (limit " + maxBytes + " bytes)");
                }
                if (bytes.length == 0) {
                    throw new FetchException("Empty response for " + url);
                }
                String contentType = response.headers().firstValue("Content-Type").orElse("");
                return new FetchedResource(url, bytes, contentType.toLowerCase(), Instant.now());
            }
        } catch (IOException e) {
            throw new FetchException("Could not fetch " + url + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FetchException("Fetch interrupted for " + url, e);
        }
    }

    private URI parse(String url) {
        if (url == null || url.isBlank()) {
            throw new FetchException("URL must not be empty");
        }
        URI uri;
        try {
            uri = URI.create(url.strip());
        } catch (IllegalArgumentException e) {
            throw new FetchException("Invalid URL: " + url, e);
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();
        if (uri.getHost() == null) {
            throw new FetchException("Invalid URL: " + url);
        }
        if (scheme.equals("https") || (allowHttp && scheme.equals("http"))) {
            return uri;
        }
        throw new FetchException("Only HTTPS URLs are allowed: " + url);
    }
}