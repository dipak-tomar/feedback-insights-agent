package dev.dipak.feedback.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Duration ttl) {
    public JwtProperties {
        if (secret == null || secret.getBytes().length < 32) {
            throw new IllegalArgumentException("app.jwt.secret must be at least 32 bytes (set APP_JWT_SECRET)");
        }
        if (ttl == null) ttl = Duration.ofHours(1);
    }
}
