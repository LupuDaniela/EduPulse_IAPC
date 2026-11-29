package com.therapypulse.ingeststatic.parse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class PdfParser {

    private static final Logger log = LoggerFactory.getLogger(PdfParser.class);

    public List<PageText> parse(Path file) {
        if (!Files.isRegularFile(file)) {
            throw new PdfParseException("File not found: " + file);
        }
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(false);
            stripper.setLineSeparator("\n");
            stripper.setParagraphEnd("\n");

            List<PageText> pages = new ArrayList<>();
            int pageCount = document.getNumberOfPages();
            for (int page = 1; page <= pageCount; page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String text = TextCleaner.clean(stripper.getText(document));
                if (!text.isBlank()) {
                    pages.add(new PageText(page, text));
                }
            }
            if (pages.isEmpty()) {
                throw new PdfParseException("No extractable text in " + file.getFileName() + " (scanned or empty PDF?)");
            }
            log.info("Parsed {}: {} pages, {} with text", file.getFileName(), pageCount, pages.size());
            return pages;
        } catch (IOException e) {
            throw new PdfParseException("Could not read PDF " + file.getFileName() + ": " + e.getMessage(), e);
        }
    }
}