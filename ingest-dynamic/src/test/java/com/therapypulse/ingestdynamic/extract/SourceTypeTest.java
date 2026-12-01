package com.therapypulse.ingestdynamic.extract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.therapypulse.ingestdynamic.fetch.FetchException;
import com.therapypulse.ingestdynamic.fetch.FetchedResource;

class SourceTypeTest {

    private static FetchedResource resource(String url, String contentType, String body) {
        return new FetchedResource(url, body.getBytes(StandardCharsets.UTF_8), contentType, Instant.now());
    }

    @Test
    void typesAreDetected() {
        assertThat(SourceType.detect(resource("https://a.org/page", "text/html; charset=utf-8", "<p>x</p>")))
                .isEqualTo(SourceType.HTML);
        assertThat(SourceType.detect(resource("https://a.org/doc", "application/pdf", "%PDF-1.7")))
                .isEqualTo(SourceType.PDF);
        assertThat(SourceType.detect(resource("https://a.org/download", "application/octet-stream", "%PDF-1.7")))
                .isEqualTo(SourceType.PDF);
        assertThat(SourceType.detect(resource("https://raw.githubusercontent.com/o/r/main/README.md", "text/plain; charset=utf-8", "# Hi")))
                .isEqualTo(SourceType.MARKDOWN);
        assertThat(SourceType.detect(resource("https://a.org/notes", "text/plain", "hello")))
                .isEqualTo(SourceType.TEXT);
    }

    @Test
    void unsupportedTypeGivesClearError() {
        assertThatThrownBy(() -> SourceType.detect(resource("https://a.org/img.png", "image/png", "png")))
                .isInstanceOf(FetchException.class)
                .hasMessageContaining("Unsupported content type");
    }
}