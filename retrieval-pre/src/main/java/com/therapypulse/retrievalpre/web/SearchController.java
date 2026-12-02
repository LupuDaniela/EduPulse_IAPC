package com.therapypulse.retrievalpre.web;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.therapypulse.retrievalpre.filter.FilterParser;
import com.therapypulse.retrievalpre.filter.FilterWhitelist;
import com.therapypulse.retrievalpre.filter.MetadataFilter;
import com.therapypulse.retrievalpre.search.SearchResponse;
import com.therapypulse.retrievalpre.search.SearchService;

@RestController
public class SearchController {

    private final FilterParser parser;
    private final SearchService service;

    public SearchController(FilterParser parser, SearchService service) {
        this.parser = parser;
        this.service = service;
    }

    @GetMapping("/search")
    public SearchResponse search(
            @RequestParam("q") String query,
            @RequestParam(value = "filter", required = false) List<String> filters,
            @RequestParam(value = "logic", required = false) String logic,
            @RequestParam(value = "topK", required = false) Integer topK) {
        MetadataFilter filter = parser.parse(filters, logic).orElse(null);
        return service.search(query, topK, filter);
    }

    @GetMapping("/search/filters")
    public Map<String, Object> filters() {
        return Map.of(
                "format", "filter=field:operator:value (repeat filter for more, use | between values for in/nin)",
                "logic", List.of("and", "or"),
                "fields", FilterWhitelist.describe());
    }
}