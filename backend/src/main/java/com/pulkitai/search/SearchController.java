package com.pulkitai.search;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code POST /api/search} - thin proxy over the Tavily search API.
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final WebSearchService webSearchService;

    public SearchController(WebSearchService webSearchService) {
        this.webSearchService = webSearchService;
    }

    @PostMapping
    public JsonNode search(@RequestBody SearchRequest request) {
        return webSearchService.search(request.query());
    }

    public record SearchRequest(String query) {
    }
}
