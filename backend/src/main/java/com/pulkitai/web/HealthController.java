package com.pulkitai.web;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Liveness endpoint used by Render's health check.
 *
 * <p>Deliberately dependency-free: it must answer {@code 200} even when the LLM
 * provider or the search API is unreachable, otherwise a transient upstream
 * failure would be mistaken for an unhealthy instance.</p>
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
