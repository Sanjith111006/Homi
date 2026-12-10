package com.homi.common.web;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * In-memory sliding-window rate limiter (ARCHITECTURE.md §15.3). Valid because the MVP runs a
 * single instance; a shared store is needed before scaling out (ARCHITECTURE.md §18.2).
 */
@Component
public class RateLimiter {

    /** Sweep keys with no recent hits every this many checks, so memory stays bounded. */
    private static final int SWEEP_EVERY = 1_000;
    private static final Duration LONGEST_WINDOW = Duration.ofHours(1);

    private final Clock clock;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
    private final AtomicInteger checks = new AtomicInteger();

    public RateLimiter(Clock clock) {
        this.clock = clock;
    }

    /**
     * Records one attempt for {@code key} and says whether it is within {@code limit} per {@code window}.
     */
    public Decision tryAcquire(String key, int limit, Duration window) {
        long now = clock.millis();
        long windowStart = now - window.toMillis();
        sweepOccasionally(now);
        Deque<Long> timestamps = hits.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() <= windowStart) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= limit) {
                long retryAfterMillis = timestamps.peekFirst() + window.toMillis() - now;
                return new Decision(false, limit, 0, Math.max(1, ceilSeconds(retryAfterMillis)));
            }
            timestamps.addLast(now);
            long resetMillis = timestamps.peekFirst() + window.toMillis() - now;
            return new Decision(true, limit, limit - timestamps.size(), ceilSeconds(resetMillis));
        }
    }

    private void sweepOccasionally(long now) {
        if (checks.incrementAndGet() % SWEEP_EVERY != 0) {
            return;
        }
        long oldestUseful = now - LONGEST_WINDOW.toMillis();
        hits.entrySet().removeIf(entry -> {
            synchronized (entry.getValue()) {
                Long last = entry.getValue().peekLast();
                return last == null || last <= oldestUseful;
            }
        });
    }

    private static long ceilSeconds(long millis) {
        return (millis + 999) / 1000;
    }

    /** Result of one check; {@code resetSeconds} doubles as {@code Retry-After} when refused. */
    public record Decision(boolean allowed, int limit, int remaining, long resetSeconds) {
    }
}
