package com.therapypulse.ingestdynamic.extract;

import java.util.Locale;

import com.therapypulse.ingestdynamic.fetch.FetchException;
import com.therapypulse.ingestdynamic.fetch.FetchedResource;

public enum SourceType {
    HTML,
    PDF,
    MARKDOWN,
    TEXT;

    public static SourceType detect(FetchedResource resource) {
        String contentType = resource.contentType() == null ? "" : resource.contentType().toLowerCase(Locale.ROOT);
        String path = pathOf(resource.url());
        byte[] body = resource.body();
        boolean pdfMagic = body.length >= 4 && body[0] == '%' && body[1] == 'P' && body[2] == 'D' && body[3] == 'F';

        if (contentType.contains("application/pdf") || pdfMagic) {
            return PDF;
        }
        if (contentType.contains("html")) {
            return HTML;
        }
        if (contentType.contains("markdown") || path.endsWith(".md") || path.endsWith(".markdown")) {
            return MARKDOWN;
        }
        if (contentType.startsWith("text/") || contentType.isEmpty() && path.endsWith(".txt")) {
            return TEXT;
        }
        throw new FetchException("Unsupported content type '" + resource.contentType() + "' for " + resource.url());
    }

    private static String pathOf(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        int cut = lower.length();
        for (char c : new char[] {'?', '#'}) {
            int index = lower.indexOf(c);
            if (index >= 0 && index < cut) {
                cut = index;
            }
        }
        return lower.substring(0, cut);
    }
}