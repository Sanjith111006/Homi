package com.homi.accounts.api;

import com.homi.accounts.application.TokenPair;
import java.time.Instant;

/** API.md §3.2 token response. The refresh token is only ever sent as a cookie. */
public record TokenResponse(String accessToken, Instant accessTokenExpiresAt, MeResponse user) {

    static TokenResponse from(TokenPair pair) {
        return new TokenResponse(pair.accessToken().value(), pair.accessToken().expiresAt(),
                MeResponse.from(pair.user()));
    }
}
