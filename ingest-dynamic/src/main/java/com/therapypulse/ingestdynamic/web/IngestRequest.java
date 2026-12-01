package com.therapypulse.ingestdynamic.web;

import java.util.List;

public record IngestRequest(List<String> urls) {
}