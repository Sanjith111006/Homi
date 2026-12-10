package com.homi.accounts.application;

import com.homi.common.security.AccessToken;
import java.time.Instant;

/**
 * Result of sign up, login and refresh: the access token for the body, the raw refresh token for
 * the {@code homi_rt} cookie only (never the body), and the user (API.md §3.2).
 */
public record TokenPair(AccessToken accessToken, String refreshToken, Instant refreshTokenExpiresAt, MeView user) {
}
