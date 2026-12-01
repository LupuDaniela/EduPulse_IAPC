package com.therapypulse.ingestdynamic.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class IngestionConfigLogger {

    private static final Logger log = LoggerFactory.getLogger(IngestionConfigLogger.class);

    private final DynamicIngestionProperties properties;

    public IngestionConfigLogger(DynamicIngestionProperties properties) {
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logConfig() {
        log.info("Dynamic ingestion config: chunkSize={}, chunkOverlap={}, embeddingModel={}, timeout={}s, maxBytes={}, allowHttp={}",
                properties.chunkSize(),
                properties.chunkOverlap(),
                properties.embeddingModel(),
                properties.fetchTimeoutSeconds(),
                properties.maxDownloadBytes(),
                properties.allowHttp());
    }
}