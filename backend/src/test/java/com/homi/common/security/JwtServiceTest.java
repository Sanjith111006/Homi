package com.homi.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.homi.support.MutableClock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder().encodeToString("x".repeat(32).getBytes());
    private static final String OTHER_SECRET = Base64.getEncoder().encodeToString("y".repeat(32).getBytes());

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-10T08:00:00Z"));

    @Test
    void issuesATokenThatVerifiesToItsUserUntilItExpires() {
        JwtService service = service(SECRET);
        UUID userId = UUID.randomUUID();

        AccessToken token = service.issue(userId);

        assertThat(token.expiresAt()).isEqualTo(clock.instant().plus(Duration.ofMinutes(15)));
        assertThat(service.verify(token.value()).userId()).isEqualTo(userId);
        clock.advance(Duration.ofMinutes(15));
        assertThat(service.verify(token.value()).status()).isEqualTo(JwtService.Verification.Status.EXPIRED);
    }

    @Test
    void rejectsTokensSignedWithAnotherKeyOrMalformed() {
        String foreign = service(OTHER_SECRET).issue(UUID.randomUUID()).value();

        assertThat(service(SECRET).verify(foreign).status()).isEqualTo(JwtService.Verification.Status.INVALID);
        assertThat(service(SECRET).verify("not-a-jwt").status()).isEqualTo(JwtService.Verification.Status.INVALID);
    }

    @Test
    void refusesToStartWithAShortOrMissingSecret_API_13_1() {
        String shortSecret = Base64.getEncoder().encodeToString("x".repeat(31).getBytes());

        assertThatThrownBy(() -> service(shortSecret)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service("")).isInstanceOf(IllegalStateException.class);
    }

    private JwtService service(String secret) {
        return new JwtService(new SecurityProperties(secret, Duration.ofMinutes(15), Duration.ofDays(7), true, ""),
                clock);
    }
}
