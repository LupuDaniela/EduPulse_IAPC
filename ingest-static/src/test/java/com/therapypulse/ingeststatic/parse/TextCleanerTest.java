package com.therapypulse.ingeststatic.parse;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextCleanerTest {

    @Test
    void ligaturesAreReplaced() {
        assertThat(TextCleaner.clean("ﬁrst ﬂoor efﬁcacy")).isEqualTo("first floor efficacy");
    }

    @Test
    void hyphenatedLineBreaksAreJoined() {
        assertThat(TextCleaner.clean("psycho-\ntherapy works")).isEqualTo("psychotherapy works");
    }

    @Test
    void wrappedLinesBecomeOneSentence() {
        assertThat(TextCleaner.clean("Therapy is\nrecommended for\nadults."))
                .isEqualTo("Therapy is recommended for adults.");
    }

    @Test
    void tableRowsStayOnSeparateLines() {
        assertThat(TextCleaner.clean("Drug Dose\nSertraline 50 mg\nFluoxetine 20 mg"))
                .isEqualTo("Drug Dose\nSertraline 50 mg\nFluoxetine 20 mg");
    }

    @Test
    void paragraphsAreKept() {
        assertThat(TextCleaner.clean("First paragraph.\n\n\n\nSecond paragraph."))
                .isEqualTo("First paragraph.\n\nSecond paragraph.");
    }

    @Test
    void extraSpacesAndPageNumbersAreRemoved() {
        assertThat(TextCleaner.clean("  Some    text  here.\n12\nPage 3 of 10\nMore text."))
                .isEqualTo("Some text here.\n\nMore text.");
    }

    @Test
    void invisibleAndBrokenCharactersAreRemoved() {
        assertThat(TextCleaner.clean("clin\u00ADical\u200B note\uFFFD\u0000")).isEqualTo("clinical note");
    }

    @Test
    void nullGivesEmptyText() {
        assertThat(TextCleaner.clean(null)).isEmpty();
    }

    @Test
    void linesSplitByBlankLineInsideSentenceAreJoined() {
        assertThat(TextCleaner.clean("to inform the\n\nplanning process. In creat-\n\ning records."))
                .isEqualTo("to inform the planning process. In creating records.");
    }
}