package com.therapypulse.ingestdynamic.extract;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.therapypulse.ingestdynamic.support.TestContent;

class HtmlExtractorTest {

    private final String text = HtmlExtractor.extract(TestContent.HTML_PAGE, "https://www.who.int/");

    @Test
    void mainContentIsKept() {
        assertThat(text).contains("Depressive disorder");
        assertThat(text).contains("Depression is a common mental disorder");
        assertThat(text).contains("There are effective treatments for depression");
        assertThat(text).contains("- poor concentration");
        assertThat(text).contains("Single episode | first and only episode");
    }

    @Test
    void titleIsAddedAtTheTop() {
        assertThat(text).startsWith("Depression fact sheet");
    }

    @Test
    void boilerplateIsRemoved() {
        assertThat(text)
                .doesNotContain("Accept cookies")
                .doesNotContain("About us")
                .doesNotContain("Health topics")
                .doesNotContain("Home / Fact sheets")
                .doesNotContain("Share on Facebook")
                .doesNotContain("Related links")
                .doesNotContain("Copyright")
                .doesNotContain("tracking")
                .doesNotContain("color:red");
    }

    @Test
    void pageWithoutMainUsesBody() {
        String result = HtmlExtractor.extract(
                "<html><body><nav>Menu</nav><div><p>Only paragraph here.</p></div></body></html>", "https://a.org/");
        assertThat(result).isEqualTo("Only paragraph here.");
    }
}