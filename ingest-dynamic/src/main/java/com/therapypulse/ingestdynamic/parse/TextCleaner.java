package com.therapypulse.ingestdynamic.parse;

import java.text.Normalizer;
import java.util.regex.Pattern;

public final class TextCleaner {

    private static final Pattern INVISIBLE = Pattern.compile("[\\p{Cc}&&[^\\n\\t]]|[\\u00AD\\u200B\\u200C\\u200D\\uFEFF\\uFFFD]");
    private static final Pattern SPACES = Pattern.compile("[ \\t]+");
    private static final Pattern EDGE_SPACES = Pattern.compile("(?m)^ +| +$");
    private static final Pattern PAGE_NUMBER_LINE = Pattern.compile("(?mi)^(page )?\\d{1,4}( of \\d{1,4})?$");
    private static final Pattern HYPHEN_BREAK = Pattern.compile("(\\p{L})-\\n{1,2}(\\p{Ll})");
    private static final Pattern WRAPPED_LINE = Pattern.compile("([^\\n.!?:;])\\n{1,2}(?=\\p{Ll})");
    private static final Pattern MANY_BLANK_LINES = Pattern.compile("\\n{3,}");

    private TextCleaner() {
    }

    public static String clean(String raw) {
        if (raw == null) {
            return "";
        }
        String text = Normalizer.normalize(raw, Normalizer.Form.NFKC);
        text = text.replace("\r\n", "\n").replace('\r', '\n');
        text = INVISIBLE.matcher(text).replaceAll("");
        text = SPACES.matcher(text).replaceAll(" ");
        text = EDGE_SPACES.matcher(text).replaceAll("");
        text = PAGE_NUMBER_LINE.matcher(text).replaceAll("");
        text = HYPHEN_BREAK.matcher(text).replaceAll("$1$2");
        text = WRAPPED_LINE.matcher(text).replaceAll("$1 ");
        text = MANY_BLANK_LINES.matcher(text).replaceAll("\n\n");
        return text.strip();
    }
}