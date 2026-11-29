package com.therapypulse.ingeststatic.support;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

public final class TestPdfs {

    private static final float TOP = 780;
    private static final float LINE = 14;

    private TestPdfs() {
    }

    public static Path pages(Path file, List<List<String>> pages) throws IOException {
        try (PDDocument document = new PDDocument()) {
            for (List<String> lines : pages) {
                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);
                try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                    writeLines(stream, 50, TOP, lines);
                }
            }
            document.save(file.toFile());
        }
        return file;
    }

    public static Path twoColumns(Path file, List<String> left, List<String> right) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                writeLines(stream, 50, TOP, left);
                writeLines(stream, 320, TOP, right);
            }
            document.save(file.toFile());
        }
        return file;
    }

    public static Path table(Path file, String[][] rows) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                float y = TOP;
                for (String[] row : rows) {
                    float x = 50;
                    for (String cell : row) {
                        writeLines(stream, x, y, List.of(cell));
                        x += 150;
                    }
                    y -= LINE * 1.5f;
                }
            }
            document.save(file.toFile());
        }
        return file;
    }

    public static Path blank(Path file) throws IOException {
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage(PDRectangle.A4));
            document.save(file.toFile());
        }
        return file;
    }

    public static Path corrupt(Path file) throws IOException {
        return Files.writeString(file, "this is not a pdf");
    }

    private static void writeLines(PDPageContentStream stream, float x, float y, List<String> lines) throws IOException {
        stream.beginText();
        stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
        stream.newLineAtOffset(x, y);
        for (String line : lines) {
            stream.showText(line);
            stream.newLineAtOffset(0, -LINE);
        }
        stream.endText();
    }
}