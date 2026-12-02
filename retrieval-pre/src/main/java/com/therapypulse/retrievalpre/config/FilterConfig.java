package com.therapypulse.retrievalpre.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

import com.therapypulse.retrievalpre.filter.FilterExpressionMapper;
import com.therapypulse.retrievalpre.filter.FilterParser;
import com.therapypulse.retrievalpre.filter.FilterWhitelist;

@Configuration
public class FilterConfig {

    private static final Logger log = LoggerFactory.getLogger(FilterConfig.class);

    private final RetrievalProperties properties;

    public FilterConfig(RetrievalProperties properties) {
        this.properties = properties;
    }

    @Bean
    public FilterParser filterParser() {
        return new FilterParser();
    }

    @Bean
    public FilterExpressionMapper filterExpressionMapper() {
        return new FilterExpressionMapper();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logConfig() {
        log.info("Retrieval config: defaultTopK={}, maxTopK={}, similarityThreshold={}, maxQueryLength={}, filterFields={}",
                properties.defaultTopK(),
                properties.maxTopK(),
                properties.similarityThreshold(),
                properties.maxQueryLength(),
                FilterWhitelist.fieldNames());
    }
}