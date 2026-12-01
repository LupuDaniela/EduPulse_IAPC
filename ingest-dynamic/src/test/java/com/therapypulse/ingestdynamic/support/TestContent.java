package com.therapypulse.ingestdynamic.support;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

public final class TestContent {

    public static final String HTML_PAGE = """
            <!DOCTYPE html>
            <html>
            <head><title>Depression fact sheet</title><script>var tracking = 1;</script><style>p{color:red}</style></head>
            <body>
              <div id="cookie-banner">We use cookies. Accept cookies to continue.</div>
              <header><a href="/">Home</a> <a href="/about">About us</a></header>
              <nav class="main-menu"><ul><li>Health topics</li><li>Countries</li></ul></nav>
              <div class="breadcrumb">Home / Fact sheets / Depression</div>
              <main>
                <h1>Depressive disorder</h1>
                <p>Depression is a common mental disorder that involves a depressed mood or loss of pleasure or interest in activities for long periods of time.</p>
                <p>There are effective treatments for depression, including psychological treatment and medication.</p>
                <h2>Symptoms</h2>
                <ul><li>poor concentration</li><li>feelings of excessive guilt</li></ul>
                <table><tr><th>Type</th><th>Description</th></tr><tr><td>Single episode</td><td>first and only episode</td></tr></table>
                <div class="share-buttons">Share on Facebook Share on X</div>
              </main>
              <aside>Related links: anxiety, bipolar</aside>
              <footer>Copyright World Health Organization. Privacy policy.</footer>
            </body>
            </html>
            """;

    public static final String MARKDOWN = """
            # Spring AI

            [![Build](https://img.shields.io/badge/build-passing-green.svg)](https://ci.example.com)

            Spring AI provides **abstractions** for building AI applications. See the [reference docs](https://docs.example.com).

            ## Getting started

            * Add the dependency
            * Configure the `ChatClient`

            ```java
            ChatClient client = ChatClient.create(model);
            ```
            """;

    private TestContent() {
    }

    public static byte[] pdf(List<String> lines) throws IOException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                stream.newLineAtOffset(50, 780);
                for (String line : lines) {
                    stream.showText(line);
                    stream.newLineAtOffset(0, -14);
                }
                stream.endText();
            }
            document.save(out);
            return out.toByteArray();
        }
    }
}