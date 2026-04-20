package com.taskmanagement.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT signing and lifetimes (HS512 requires a secret of at least 64 bytes when used raw).
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        long accessExpirationMs,
        long refreshExpirationMs,
        String issuer
) {
}
