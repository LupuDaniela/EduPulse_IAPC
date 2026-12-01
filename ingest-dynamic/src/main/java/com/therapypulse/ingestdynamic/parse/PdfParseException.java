package com.therapypulse.ingestdynamic.parse;

public class PdfParseException extends RuntimeException {

    public PdfParseException(String message) {
        super(message);
    }

    public PdfParseException(String message, Throwable cause) {
        super(message, cause);
    }
}