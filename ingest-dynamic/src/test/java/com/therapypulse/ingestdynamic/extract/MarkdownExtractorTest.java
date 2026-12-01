package com.therapypulse.ingestdynamic.extract;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.therapypulse.ingestdynamic.support.TestContent;

class MarkdownExtractorTest {

    private final String text = MarkdownExtractor.extract(TestContent.MARKDOWN);

    @Test
    void textAndHeadingsAreKept() {
        assertThat(text).contains("Spring AI");
        assertThat(text).contains("Getting started");
        assertThat(text).contains("Spring AI provides abstractions for building AI applications.");
    }

    @Test
    void linksKeepTheirTextOnly() {
        assertThat(text).contains("See the reference docs.");
        assertThat(text).doesNotContain("https://docs.example.com");
    }

    @Test
    void badgesAndMarkupAreRemoved() {
        assertThat(text)
                .doesNotContain("img.shields.io")
                .doesNotContain("**")
                .doesNotContain("```")
                .doesNotContain("# ");
    }

    @Test
    void listItemsAreKept() {
        assertThat(text).contains("- Add the dependency");
        assertThat(text).contains("- Configure the ChatClient");
    }
}