package com.kaamsetu.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Public health check endpoint reporting service status and minimum supported app version.
@RestController
public class HealthController {

    private final String minAppVersion;

    public HealthController(@Value("${app.min-version:1.0.0}") String minAppVersion) {
        this.minAppVersion = minAppVersion;
    }

    @GetMapping("/api/health")
    public HealthResponse health() {
        return new HealthResponse("OK", minAppVersion);
    }

    public record HealthResponse(String status, String minAppVersion) {
    }
}
