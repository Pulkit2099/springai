package com.pulkitai.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view over the {@code app.*} block of {@code application.yml}.
 *
 * <p>Keeps file locations and the optional web-search integration in one
 * injectable place instead of scattering {@code @Value} annotations around.</p>
 *
 * @param profileFile absolute path to the persona {@code profile.json}
 * @param personaDir  directory that holds the uploaded persona images
 * @param webSearch   Tavily web-search settings
 * @param cors        browser origins allowed to call the API
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String profileFile, String personaDir, WebSearch webSearch, Cors cors) {

    /**
     * @param allowedOrigins comma separated list, e.g.
     *                       {@code http://localhost:3000,https://my-app.vercel.app}
     */
    public record Cors(String allowedOrigins) {

        public String[] origins() {
            if (allowedOrigins == null || allowedOrigins.isBlank()) {
                return new String[0];
            }
            return java.util.Arrays.stream(allowedOrigins.split(","))
                    .map(String::trim)
                    .filter(origin -> !origin.isEmpty())
                    .toArray(String[]::new);
        }
    }


    /**
     * @param enabled   master switch - mirrors the old {@code SEARCH_ENABLED} flag
     * @param apiKey    Tavily API key
     * @param baseUrl   Tavily base URL (overridable for tests)
     * @param timeoutMs per-request timeout in milliseconds
     */
    public record WebSearch(boolean enabled, String apiKey, String baseUrl, long timeoutMs) {

        public boolean usable() {
            return enabled && apiKey != null && !apiKey.isBlank();
        }

        public Duration timeout() {
            return Duration.ofMillis(timeoutMs);
        }
    }
}
