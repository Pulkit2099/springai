package com.pulkitai.search;

import java.time.Duration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pulkitai.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

/**
 * Optional live web-search fallback backed by the Tavily HTTP API.
 *
 * <p>Used in two places: injected into the chat system-prompt for current-events
 * questions, and exposed directly at {@code POST /api/search}.</p>
 */
@Service
public class WebSearchService {

    private static final Logger log = LoggerFactory.getLogger(WebSearchService.class);

    private final AppProperties.WebSearch config;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public WebSearchService(AppProperties props, ObjectMapper objectMapper) {
        this.config = props.webSearch();
        this.objectMapper = objectMapper;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(config.timeout());
        factory.setReadTimeout(config.timeout());

        this.restClient = RestClient.builder()
                .baseUrl(config.baseUrl())
                .requestFactory(factory)
                .build();
    }

    public boolean isEnabled() {
        return config.usable();
    }

    /** Raw Tavily response, passed straight through to the client. */
    public JsonNode search(String query) {
        if (!isEnabled()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "SEARCH_API_KEY not configured");
        }
        if (query == null || query.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query is required");
        }

        TavilyRequest payload = new TavilyRequest(config.apiKey(), query, "basic", true, 5);

        try {
            String body = restClient.post()
                    .uri("/search")
                    .header("Authorization", "Bearer " + config.apiKey())
                    .body(payload)
                    .retrieve()
                    .body(String.class);
            return objectMapper.readTree(body);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Tavily search request failed for query '{}'", query, e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Search API request failed");
        }
    }

    /**
     * Condenses the Tavily response into the paragraph that gets appended to the
     * system prompt. Returns {@code null} when search is off or fails, so the chat
     * still works without a search key.
     */
    public String context(String query) {
        if (!isEnabled() || query == null || query.isBlank()) {
            return null;
        }
        try {
            JsonNode data = search(query);

            StringBuilder out = new StringBuilder();
            if (data.hasNonNull("answer")) {
                out.append("Answer: ").append(data.get("answer").asText()).append('\n');
            }
            JsonNode results = data.get("results");
            if (results != null && results.isArray()) {
                int limit = Math.min(3, results.size());
                for (int i = 0; i < limit; i++) {
                    JsonNode r = results.get(i);
                    if (r.hasNonNull("title") && r.hasNonNull("content")) {
                        out.append(r.get("title").asText())
                                .append(": ")
                                .append(r.get("content").asText())
                                .append('\n');
                    }
                }
            }
            return out.toString().isBlank() ? null : out.toString().trim();
        } catch (Exception e) {
            // Search is best-effort: never break the chat because of it
            log.warn("Web search skipped for query '{}': {}", query, e.getMessage());
            return null;
        }
    }

    private record TavilyRequest(String api_key, String query, String search_depth,
                                 boolean include_answer, int max_results) {
    }
}
