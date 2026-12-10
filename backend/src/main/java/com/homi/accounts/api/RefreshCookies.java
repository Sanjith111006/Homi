package com.homi.accounts.api;

import com.homi.common.security.SecurityProperties;
import java.time.Duration;
import java.time.Instant;
import java.time.Clock;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * The {@code homi_rt} refresh cookie: HttpOnly, Secure, SameSite=Strict, scoped to the auth paths
 * (API.md §3.1). {@code Secure} is switched off only by the {@code dev} profile for local http.
 */
@Component
class RefreshCookies {

    static final String NAME = "homi_rt";
    static final String PATH = "/api/v1/auth";

    private final boolean secure;
    private final Clock clock;

    RefreshCookies(SecurityProperties properties, Clock clock) {
        this.secure = properties.secureCookie();
        this.clock = clock;
    }

    String issue(String value, Instant expiresAt) {
        Duration maxAge = Duration.between(clock.instant(), expiresAt);
        return base(value).maxAge(maxAge).build().toString();
    }

    String clear() {
        return base("").maxAge(Duration.ZERO).build().toString();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(PATH);
    }
}
