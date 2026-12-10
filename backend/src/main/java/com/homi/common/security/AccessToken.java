package com.homi.common.security;

import java.time.Instant;

/** A signed access token and its expiry (API.md §3.2). */
public record AccessToken(String value, Instant expiresAt) {
}
