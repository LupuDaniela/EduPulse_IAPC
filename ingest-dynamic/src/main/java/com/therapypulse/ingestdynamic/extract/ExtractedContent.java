package com.therapypulse.ingestdynamic.extract;

import java.util.List;

import com.therapypulse.ingestdynamic.parse.PageText;

public record ExtractedContent(SourceType type, List<PageText> pages) {
}