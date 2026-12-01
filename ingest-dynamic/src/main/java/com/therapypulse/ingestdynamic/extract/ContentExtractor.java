package com.therapypulse.ingestdynamic.extract;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.therapypulse.ingestdynamic.fetch.FetchException;
import com.therapypulse.ingestdynamic.fetch.FetchedResource;
import com.therapypulse.ingestdynamic.parse.PageText;
import com.therapypulse.ingestdynamic.parse.PdfParser;
import com.therapypulse.ingestdynamic.parse.TextCleaner;

@Component
public class ContentExtractor {

    private final PdfParser pdfParser;

    public ContentExtractor(PdfParser pdfParser) {
        this.pdfParser = pdfParser;
    }

    public ExtractedContent extract(FetchedResource resource) {
        SourceType type = SourceType.detect(resource);
        List<PageText> pages = switch (type) {
            case PDF -> pdfParser.parse(resource.body(), resource.url());
            case HTML -> single(HtmlExtractor.extract(decode(resource), resource.url()));
            case MARKDOWN -> single(MarkdownExtractor.extract(decode(resource)));
            case TEXT -> single(TextCleaner.clean(decode(resource)));
        };
        if (pages.isEmpty() || pages.stream().allMatch(p -> p.text().isBlank())) {
            throw new FetchException("No readable text found at " + resource.url());
        }
        return new ExtractedContent(type, pages);
    }

    private static List<PageText> single(String text) {
        return text.isBlank() ? List.of() : List.of(new PageText(1, text));
    }

    private static String decode(FetchedResource resource) {
        return new String(resource.body(), charsetOf(resource.contentType()));
    }

    private static Charset charsetOf(String contentType) {
        if (contentType != null) {
            for (String part : contentType.split(";")) {
                String trimmed = part.strip().toLowerCase(Locale.ROOT);
                if (trimmed.startsWith("charset=")) {
                    try {
                        return Charset.forName(trimmed.substring("charset=".length()).replace("\"", ""));
                    } catch (RuntimeException ignored) {
                        return StandardCharsets.UTF_8;
                    }
                }
            }
        }
        return StandardCharsets.UTF_8;
    }
}