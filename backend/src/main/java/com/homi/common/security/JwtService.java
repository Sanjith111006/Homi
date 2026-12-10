package com.homi.common.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

/**
 * Issues and verifies HS256 access tokens with claims {@code sub}, {@code iat}, {@code exp} and
 * {@code jti} only (API.md §3.1). Role and household are never in the token (ARCHITECTURE.md §9.1).
 */
@Component
public class JwtService {

    /** API.md §13.1: the application refuses to start with a shorter secret. */
    static final int MIN_SECRET_BYTES = 32;

    private final NimbusJwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private final Duration accessTokenTtl;
    private final Clock clock;

    public JwtService(SecurityProperties properties, Clock clock) {
        SecretKey key = new SecretKeySpec(decodeSecret(properties.jwtSecret()), "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        // Expiry is checked against the injected clock in verify(), so expired tokens get TOKEN_EXPIRED
        this.decoder.setJwtValidator(token -> OAuth2TokenValidatorResult.success());
        this.accessTokenTtl = properties.accessTokenTtl();
        this.clock = clock;
    }

    public AccessToken issue(UUID userId) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(accessTokenTtl);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(value, expiresAt);
    }

    /** Verifies signature and expiry and returns the user ID. */
    public Verification verify(String token) {
        Jwt jwt;
        try {
            jwt = decoder.decode(token);
        } catch (JwtException invalid) {
            return Verification.INVALID;
        }
        Instant expiresAt = jwt.getExpiresAt();
        if (expiresAt == null || !clock.instant().isBefore(expiresAt)) {
            return Verification.EXPIRED;
        }
        return parseUserId(jwt.getSubject()).map(Verification::valid).orElse(Verification.INVALID);
    }

    private static Optional<UUID> parseUserId(String subject) {
        try {
            return Optional.of(UUID.fromString(subject));
        } catch (IllegalArgumentException | NullPointerException invalid) {
            return Optional.empty();
        }
    }

    private static byte[] decodeSecret(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET must be set (API.md §13.1)");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(secret.trim());
        } catch (IllegalArgumentException notBase64) {
            throw new IllegalStateException("JWT_SECRET must be base64", notBase64);
        }
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes (API.md §13.1)");
        }
        return bytes;
    }

    /** Outcome of verifying a token. {@code userId} is present only when {@code status} is VALID. */
    public record Verification(Status status, UUID userId) {

        static final Verification INVALID = new Verification(Status.INVALID, null);
        static final Verification EXPIRED = new Verification(Status.EXPIRED, null);

        static Verification valid(UUID userId) {
            return new Verification(Status.VALID, userId);
        }

        public enum Status { VALID, EXPIRED, INVALID }
    }
}
