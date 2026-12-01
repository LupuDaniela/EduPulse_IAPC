package com.therapypulse.ingestdynamic.parse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

@Component
public class PdfParser {

    public List<PageText> parse(byte[] bytes, String name) {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(false);
            stripper.setLineSeparator("\n");
            stripper.setParagraphEnd("\n");

            List<PageText> pages = new ArrayList<>();
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String text = TextCleaner.clean(stripper.getText(document));
                if (!text.isBlank()) {
                    pages.add(new PageText(page, text));
                }
            }
            if (pages.isEmpty()) {
                throw new PdfParseException("No extractable text in " + name + " (scanned or empty PDF?)");
            }
            return pages;
        } catch (IOException e) {
            throw new PdfParseException("Could not read PDF " + name + ": " + e.getMessage(), e);
        }
    }
}