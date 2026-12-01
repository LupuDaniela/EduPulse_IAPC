package com.therapypulse.ingestdynamic.extract;

import java.util.regex.Pattern;

import com.therapypulse.ingestdynamic.parse.TextCleaner;

public final class MarkdownExtractor {

    private static final Pattern HTML_COMMENT = Pattern.compile("(?s)<!--.*?-->");
    private static final Pattern IMAGE = Pattern.compile("!\\[[^\\]]*]\\([^)]*\\)");
    private static final Pattern EMPTY_LINK = Pattern.compile("\\[\\s*]\\([^)]*\\)");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]+)]\\([^)]*\\)");
    private static final Pattern REFERENCE_LINE = Pattern.compile("(?m)^\\s*\\[[^\\]]+]:\\s*\\S+.*$");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern CODE_FENCE = Pattern.compile("(?m)^\\s*(```|~~~).*$");
    private static final Pattern HEADING = Pattern.compile("(?m)^\\s{0,3}#{1,6}\\s*");
    private static final Pattern HORIZONTAL_RULE = Pattern.compile("(?m)^\\s*([-*_]\\s*){3,}$");
    private static final Pattern EMPHASIS = Pattern.compile("(\\*\\*|__|`)");
    private static final Pattern LIST_MARKER = Pattern.compile("(?m)^\\s*[*+]\\s+");

    private MarkdownExtractor() {
    }

    public static String extract(String markdown) {
        if (markdown == null) {
            return "";
        }
        String text = markdown;
        text = HTML_COMMENT.matcher(text).replaceAll("");
        text = IMAGE.matcher(text).replaceAll("");
        text = EMPTY_LINK.matcher(text).replaceAll("");
        text = LINK.matcher(text).replaceAll("$1");
        text = REFERENCE_LINE.matcher(text).replaceAll("");
        text = HTML_TAG.matcher(text).replaceAll("");
        text = CODE_FENCE.matcher(text).replaceAll("");
        text = HEADING.matcher(text).replaceAll("\n");
        text = HORIZONTAL_RULE.matcher(text).replaceAll("");
        text = EMPHASIS.matcher(text).replaceAll("");
        text = LIST_MARKER.matcher(text).replaceAll("- ");
        return TextCleaner.clean(text);
    }
}