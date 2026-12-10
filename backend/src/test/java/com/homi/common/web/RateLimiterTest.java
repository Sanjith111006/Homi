package com.homi.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.homi.support.MutableClock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-10T08:00:00Z"));
    private final RateLimiter limiter = new RateLimiter(clock);

    @Test
    void refusesTheRequestAfterTheLimitAndSaysWhenToRetry_API_12_2() {
        for (int i = 0; i < 3; i++) {
            assertThat(limiter.tryAcquire("k", 3, Duration.ofMinutes(1)).allowed()).isTrue();
            clock.advance(Duration.ofSeconds(10));
        }

        RateLimiter.Decision refused = limiter.tryAcquire("k", 3, Duration.ofMinutes(1));

        assertThat(refused.allowed()).isFalse();
        assertThat(refused.remaining()).isZero();
        assertThat(refused.resetSeconds()).isEqualTo(30);
    }

    @Test
    void slidesTheWindowSoOldRequestsStopCounting() {
        limiter.tryAcquire("k", 1, Duration.ofMinutes(1));
        clock.advance(Duration.ofMinutes(1));

        assertThat(limiter.tryAcquire("k", 1, Duration.ofMinutes(1)).allowed()).isTrue();
    }

    @Test
    void countsEachKeySeparately() {
        limiter.tryAcquire("a", 1, Duration.ofMinutes(1));

        assertThat(limiter.tryAcquire("b", 1, Duration.ofMinutes(1)).allowed()).isTrue();
        assertThat(limiter.tryAcquire("a", 1, Duration.ofMinutes(1)).allowed()).isFalse();
    }
}
