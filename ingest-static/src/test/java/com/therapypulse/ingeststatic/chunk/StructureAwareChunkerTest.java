package com.therapypulse.ingeststatic.chunk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.therapypulse.ingeststatic.parse.PageText;

class StructureAwareChunkerTest {

    private final StructureAwareChunker chunker = new StructureAwareChunker(200, 50);

    private static String sentences(int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(i -> "Sentence number " + i + " talks about therapy.")
                .collect(Collectors.joining(" "));
    }

    @Test
    void shortPageGivesOneChunk() {
        List<TextChunk> chunks = chunker.chunk(List.of(new PageText(1, "A short page.")));
        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).text()).isEqualTo("A short page.");
        assertThat(chunks.get(0).page()).isEqualTo(1);
        assertThat(chunks.get(0).chunkIndex()).isZero();
    }

    @Test
    void noChunkIsBiggerThanChunkSize() {
        List<TextChunk> chunks = chunker.chunk(List.of(new PageText(1, sentences(40))));
        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks).allSatisfy(c -> assertThat(c.text().length()).isLessThanOrEqualTo(200));
    }

    @Test
    void neighbouringChunksOverlap() {
        List<TextChunk> chunks = chunker.chunk(List.of(new PageText(1, sentences(40))));
        for (int i = 1; i < chunks.size(); i++) {
            String previous = chunks.get(i - 1).text();
            String start = chunks.get(i).text().substring(0, 20);
            assertThat(previous).contains(start);
        }
    }

    @Test
    void zeroOverlapRepeatsNothing() {
        StructureAwareChunker noOverlap = new StructureAwareChunker(200, 0);
        String text = sentences(40);
        List<TextChunk> chunks = noOverlap.chunk(List.of(new PageText(1, text)));
        String joined = chunks.stream().map(TextChunk::text).collect(Collectors.joining(" "));
        assertThat(joined).isEqualTo(text);
    }

    @Test
    void paragraphsAreNotCutInTheMiddle() {
        String first = "First paragraph about anxiety treatment.";
        String second = "Second paragraph about depression treatment.";
        StructureAwareChunker small = new StructureAwareChunker(60, 0);
        List<TextChunk> chunks = small.chunk(List.of(new PageText(1, first + "\n\n" + second)));
        assertThat(chunks).extracting(TextChunk::text).containsExactly(first, second);
    }

    @Test
    void chunkIndexContinuesAcrossPagesAndPageIsKept() {
        List<TextChunk> chunks = chunker.chunk(List.of(
                new PageText(1, sentences(10)),
                new PageText(2, sentences(10))));
        assertThat(chunks).extracting(TextChunk::chunkIndex)
                .containsExactlyElementsOf(IntStream.range(0, chunks.size()).boxed().toList());
        assertThat(chunks.get(0).page()).isEqualTo(1);
        assertThat(chunks.get(chunks.size() - 1).page()).isEqualTo(2);
    }

    @Test
    void veryLongWordIsSplitSafely() {
        String longWord = "x".repeat(500);
        List<TextChunk> chunks = chunker.chunk(List.of(new PageText(1, longWord)));
        assertThat(chunks).allSatisfy(c -> assertThat(c.text().length()).isLessThanOrEqualTo(200));
        assertThat(chunks.stream().map(TextChunk::text).collect(Collectors.joining()).replace(" ", ""))
                .contains("x".repeat(100));
    }

    @Test
    void emptyInputGivesNoChunks() {
        assertThat(chunker.chunk(List.of())).isEmpty();
    }

    @Test
    void invalidSettingsAreRejected() {
        assertThatThrownBy(() -> new StructureAwareChunker(100, 100))
                .isInstanceOf(IllegalArgumentException.class);
    }
}