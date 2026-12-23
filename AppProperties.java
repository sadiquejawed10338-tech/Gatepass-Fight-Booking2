package com.gatepass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Typed view of the "app.*" block in application.yml. Values come from environment variables / .env. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cors cors, Gemini gemini) {

    public record Jwt(String secret, long expiryMinutes) {}

    public record Cors(String allowedOrigin) {}

    public record Gemini(String apiKey, String chatModel, String embedModel, String baseUrl) {}
}
