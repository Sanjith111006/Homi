package com.homi.common.web;

import java.time.Duration;
import java.time.Instant;

/**
 * What to do with a request whose {@code Idempotency-Key} is already stored (API.md §2.5). Pure
 * logic, unit-tested without a database.
 */
final class IdempotencyDecision {

    /** API.md §2.5, DATABASE.md §4.12: keys are kept for 24 hours; older ones may be used again. */
    static final Duration KEY_LIFETIME = Duration.ofHours(24);
    /**
     * A request still marked "in progress" after this long died without finishing (for example a
     * restart), so a retry may take the key over instead of waiting 24 hours.
     */
    static final Duration STALE_CLAIM = Duration.ofSeconds(60);
    /** HTTP 102 Processing marks a key whose first request has not finished yet. */
    static final int IN_PROGRESS_STATUS = 102;

    enum Outcome {
        /** Run the action now (the key was free, expired, or its claim went stale). */
        TAKE_OVER,
        /** The first request is still running: {@code 409 REQUEST_IN_PROGRESS}. */
        IN_PROGRESS,
        /** The key was used on another endpoint: {@code 422 IDEMPOTENCY_KEY_REUSED}. */
        REUSED,
        /** Return the stored response; do not repeat the action. */
        REPLAY
    }

    private IdempotencyDecision() {
    }

    static Outcome decide(String storedEndpoint, int storedStatus, Instant storedAt, String endpoint, Instant now) {
        if (!storedAt.isAfter(now.minus(KEY_LIFETIME))) {
            return Outcome.TAKE_OVER;
        }
        if (!storedEndpoint.equals(endpoint)) {
            return Outcome.REUSED;
        }
        if (storedStatus == IN_PROGRESS_STATUS) {
            return storedAt.isAfter(now.minus(STALE_CLAIM)) ? Outcome.IN_PROGRESS : Outcome.TAKE_OVER;
        }
        return Outcome.REPLAY;
    }
}
