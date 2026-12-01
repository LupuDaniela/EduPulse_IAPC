package com.therapypulse.ingestdynamic.chunk;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.therapypulse.ingestdynamic.config.DynamicIngestionProperties;
import com.therapypulse.ingestdynamic.parse.PageText;

@Component
public class StructureAwareChunker {

    private static final Pattern PARAGRAPH = Pattern.compile("\\n\\s*\\n");
    private static final Pattern SENTENCE = Pattern.compile("(?<=[.!?])\\s+");

    private final int chunkSize;
    private final int overlap;
    private final int maxUnit;

    @Autowired
    public StructureAwareChunker(DynamicIngestionProperties properties) {
        this(properties.chunkSize(), properties.chunkOverlap());
    }

    public StructureAwareChunker(int chunkSize, int overlap) {
        if (chunkSize <= 0 || overlap < 0 || overlap >= chunkSize) {
            throw new IllegalArgumentException("Need chunkSize > 0 and 0 <= overlap < chunkSize");
        }
        this.chunkSize = chunkSize;
        this.overlap = overlap;
        this.maxUnit = Math.max(1, chunkSize - overlap - 2);
    }

    public List<TextChunk> chunk(List<PageText> pages) {
        List<TextChunk> chunks = new ArrayList<>();
        for (PageText page : pages) {
            for (String text : chunkPage(page.text())) {
                chunks.add(new TextChunk(page.page(), chunks.size(), text));
            }
        }
        return chunks;
    }

    private List<String> chunkPage(String text) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (Unit unit : units(text)) {
            String separator = current.isEmpty() ? "" : (unit.newParagraph() ? "\n\n" : " ");
            if (!current.isEmpty() && current.length() + separator.length() + unit.text().length() > chunkSize) {
                String done = current.toString();
                result.add(done);
                current = new StringBuilder(overlapTail(done));
                separator = current.isEmpty() ? "" : " ";
            }
            current.append(separator).append(unit.text());
        }
        if (!current.isEmpty()) {
            result.add(current.toString());
        }
        return result;
    }

    private List<Unit> units(String text) {
        List<Unit> units = new ArrayList<>();
        for (String paragraph : PARAGRAPH.split(text)) {
            String trimmed = paragraph.strip();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.length() <= maxUnit) {
                units.add(new Unit(trimmed, true));
                continue;
            }
            boolean first = true;
            for (String sentence : SENTENCE.split(trimmed)) {
                for (String piece : hardSplit(sentence.strip())) {
                    units.add(new Unit(piece, first));
                    first = false;
                }
            }
        }
        return units;
    }

    private List<String> hardSplit(String text) {
        List<String> pieces = new ArrayList<>();
        String rest = text;
        while (rest.length() > maxUnit) {
            int cut = rest.lastIndexOf(' ', maxUnit);
            if (cut <= 0) {
                cut = maxUnit;
            }
            pieces.add(rest.substring(0, cut).strip());
            rest = rest.substring(cut).strip();
        }
        if (!rest.isEmpty()) {
            pieces.add(rest);
        }
        return pieces;
    }

    private String overlapTail(String text) {
        if (overlap == 0) {
            return "";
        }
        if (text.length() <= overlap) {
            return text;
        }
        int start = text.length() - overlap;
        while (start < text.length() && !Character.isWhitespace(text.charAt(start - 1))) {
            start++;
        }
        return text.substring(start).strip();
    }

    private record Unit(String text, boolean newParagraph) {
    }
}