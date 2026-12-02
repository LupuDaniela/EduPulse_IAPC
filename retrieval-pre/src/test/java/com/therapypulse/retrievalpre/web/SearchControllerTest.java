package com.therapypulse.retrievalpre.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.therapypulse.retrievalpre.filter.FilterParser;
import com.therapypulse.retrievalpre.filter.MetadataFilter;
import com.therapypulse.retrievalpre.search.SearchResponse;
import com.therapypulse.retrievalpre.search.SearchService;

class SearchControllerTest {

    private SearchService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(SearchService.class);
        when(service.search(any(), any(), any())).thenReturn(new SearchResponse("q", null, 5, 0, 1, List.of()));
        mvc = MockMvcBuilders.standaloneSetup(new SearchController(new FilterParser(), service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void noFilterCallsServiceWithNullFilter() throws Exception {
        mvc.perform(get("/search").param("q", "anxiety"))
                .andExpect(status().isOk());
        verify(service).search(eq("anxiety"), isNull(), isNull());
    }

    @Test
    void validAndFilterReachesService() throws Exception {
        mvc.perform(get("/search")
                        .param("q", "anxiety")
                        .param("filter", "source_type:eq:PDF", "page:gte:10")
                        .param("logic", "and"))
                .andExpect(status().isOk());
        verify(service).search(eq("anxiety"), isNull(), any(MetadataFilter.class));
    }

    @Test
    void invalidFieldReturns400WithValidFields() throws Exception {
        mvc.perform(get("/search").param("q", "anxiety").param("filter", "password:eq:x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid filter"))
                .andExpect(jsonPath("$.details[0]").exists())
                .andExpect(jsonPath("$.validFields.source_type").exists())
                .andExpect(jsonPath("$.validFields.page.operators").isArray());
        verify(service, never()).search(any(), any(), any());
    }

    @Test
    void missingQueryReturns400() throws Exception {
        mvc.perform(get("/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Missing required parameter 'q'"));
    }
}