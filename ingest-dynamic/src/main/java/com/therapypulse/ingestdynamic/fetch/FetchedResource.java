package com.therapypulse.ingestdynamic.fetch;

import java.time.Instant;

public record FetchedResource(String url, byte[] body, String contentType, Instant fetchedAt) {
}