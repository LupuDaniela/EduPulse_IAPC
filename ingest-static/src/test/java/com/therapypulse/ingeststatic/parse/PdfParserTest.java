package com.therapypulse.ingeststatic.parse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.therapypulse.ingeststatic.support.TestPdfs;

class PdfParserTest {

    @TempDir
    Path dir;

    private final PdfParser parser = new PdfParser();

    @Test
    void eachPageKeepsItsPageNumber() throws Exception {
        Path pdf = TestPdfs.pages(dir.resolve("simple.pdf"), List.of(
                List.of("Page one talks about anxiety."),
                List.of("Page two talks about depression.")));
        List<PageText> pages = parser.parse(pdf);
        assertThat(pages).extracting(PageText::page).containsExactly(1, 2);
        assertThat(pages.get(0).text()).contains("anxiety");
        assertThat(pages.get(1).text()).contains("depression");
    }

    @Test
    void twoColumnsAreReadOneAfterTheOther() throws Exception {
        Path pdf = TestPdfs.twoColumns(dir.resolve("columns.pdf"),
                List.of("Cognitive therapy is", "recommended for adults", "with mild depression."),
                List.of("Group sessions are", "useful for teenagers", "with social anxiety."));
        String text = parser.parse(pdf).get(0).text();
        assertThat(text).contains("Cognitive therapy is recommended for adults with mild depression.");
        assertThat(text).contains("Group sessions are useful for teenagers with social anxiety.");
        assertThat(text.indexOf("Cognitive")).isLessThan(text.indexOf("Group"));
    }

    @Test
    void tableCellsAreKept() throws Exception {
        Path pdf = TestPdfs.table(dir.resolve("table.pdf"), new String[][] {
                {"Medication", "Dose", "Frequency"},
                {"Sertraline", "50 mg", "Daily"},
                {"Fluoxetine", "20 mg", "Daily"}});
        String text = parser.parse(pdf).get(0).text();
        assertThat(text).contains("Medication", "Dose", "Sertraline", "50 mg", "Fluoxetine", "20 mg");
    }

    @Test
    void corruptFileThrowsClearError() throws Exception {
        Path pdf = TestPdfs.corrupt(dir.resolve("corrupt.pdf"));
        assertThatThrownBy(() -> parser.parse(pdf))
                .isInstanceOf(PdfParseException.class)
                .hasMessageContaining("Could not read PDF");
    }

    @Test
    void pdfWithoutTextThrowsClearError() throws Exception {
        Path pdf = TestPdfs.blank(dir.resolve("blank.pdf"));
        assertThatThrownBy(() -> parser.parse(pdf))
                .isInstanceOf(PdfParseException.class)
                .hasMessageContaining("No extractable text");
    }

    @Test
    void missingFileThrowsClearError() {
        assertThatThrownBy(() -> parser.parse(dir.resolve("missing.pdf")))
                .isInstanceOf(PdfParseException.class)
                .hasMessageContaining("File not found");
    }
}