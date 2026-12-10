package com.homi.common.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Security settings from {@code homi.security.*} (API.md §13.1). Values come from environment
 * variables; there is no default JWT secret.
 */
@ConfigurationProperties("homi.security")
public record SecurityProperties(
        String jwtSecret,
        Duration accessTokenTtl,
        Duration refreshTokenTtl,
        boolean secureCookie,
        String trustedProxyHeader) {
}
