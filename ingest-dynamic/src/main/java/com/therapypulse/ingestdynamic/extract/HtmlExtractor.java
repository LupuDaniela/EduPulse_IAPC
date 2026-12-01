package com.therapypulse.ingestdynamic.extract;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import com.therapypulse.ingestdynamic.parse.TextCleaner;

public final class HtmlExtractor {

    private static final String BOILERPLATE_TAGS =
            "script, style, noscript, iframe, svg, canvas, template, nav, header, footer, aside, form, button, "
                    + "[role=navigation], [role=banner], [role=contentinfo], [role=search], [role=dialog], "
                    + "[aria-hidden=true], [hidden]";

    private static final List<String> BOILERPLATE_CONTAINS = List.of("cookie", "consent", "gdpr");

    private static final List<String> BOILERPLATE_PREFIXES = List.of(
            "breadcrumb", "navbar", "nav-", "menu", "sidebar", "social", "share", "newsletter", "skip",
            "site-header", "site-footer", "page-header", "page-footer", "banner", "related", "promo");

    private static final String MAIN_CANDIDATES = "main, article, [role=main], #main-content, #content, .content";

    private static final Set<String> PROTECTED_TAGS = Set.of("html", "body", "main", "article");

    private static final Set<String> BLOCK_TAGS = Set.of(
            "h1", "h2", "h3", "h4", "h5", "h6", "p", "li", "pre", "blockquote", "tr", "dt", "dd", "figcaption");

    private HtmlExtractor() {
    }

    public static String extract(String html, String baseUrl) {
        Document document = Jsoup.parse(html, baseUrl);
        String title = document.title().strip();
        Element body = document.body();
        if (body == null) {
            return TextCleaner.clean(title);
        }

        body.select(BOILERPLATE_TAGS).remove();
        for (Element element : body.select("*")) {
            if (element != body && isBoilerplate(element)) {
                element.remove();
            }
        }

        Element root = pickMainContent(body);
        String text = blocksToText(root);
        if (text.isBlank()) {
            text = root.text();
        }
        if (!title.isEmpty() && !text.startsWith(title)) {
            text = title + "\n\n" + text;
        }
        return TextCleaner.clean(text);
    }

    private static boolean isBoilerplate(Element element) {
        if (element.parent() == null || PROTECTED_TAGS.contains(element.tagName())
                || "main".equals(element.attr("role"))) {
            return false;
        }
        String id = element.id().toLowerCase(Locale.ROOT);
        if (matches(id)) {
            return true;
        }
        for (String className : element.classNames()) {
            if (matches(className.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static boolean matches(String token) {
        if (token.isEmpty()) {
            return false;
        }
        for (String word : BOILERPLATE_CONTAINS) {
            if (token.contains(word)) {
                return true;
            }
        }
        for (String prefix : BOILERPLATE_PREFIXES) {
            if (token.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static Element pickMainContent(Element body) {
        Element best = null;
        int bestLength = 0;
        for (Element candidate : body.select(MAIN_CANDIDATES)) {
            int length = candidate.text().length();
            if (length > bestLength) {
                best = candidate;
                bestLength = length;
            }
        }
        return best != null && bestLength >= 200 ? best : body;
    }

    private static String blocksToText(Element root) {
        StringBuilder text = new StringBuilder();
        Elements blocks = root.select(String.join(",", BLOCK_TAGS));
        for (Element block : blocks) {
            if (hasBlockAncestor(block, root)) {
                continue;
            }
            String line = blockText(block);
            if (!line.isBlank()) {
                text.append(line).append("\n\n");
            }
        }
        return text.toString();
    }

    private static String blockText(Element block) {
        return switch (block.tagName()) {
            case "li" -> "- " + block.text().strip();
            case "tr" -> block.select("th, td").stream()
                    .map(cell -> cell.text().strip())
                    .filter(cell -> !cell.isEmpty())
                    .collect(Collectors.joining(" | "));
            default -> block.text().strip();
        };
    }

    private static boolean hasBlockAncestor(Element block, Element root) {
        for (Element parent = block.parent(); parent != null && parent != root; parent = parent.parent()) {
            if (BLOCK_TAGS.contains(parent.tagName())) {
                return true;
            }
        }
        return false;
    }
}