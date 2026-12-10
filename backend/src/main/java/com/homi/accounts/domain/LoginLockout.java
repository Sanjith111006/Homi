package com.homi.accounts.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Account lockout rule (FR-ACC-05): after 5 failed logins within 15 minutes the account is locked
 * for 15 minutes. Pure logic, no Spring or database.
 */
public final class LoginLockout {

    public static final int MAX_FAILURES = 5;
    public static final Duration FAILURE_WINDOW = Duration.ofMinutes(15);
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private LoginLockout() {
    }

    /** Remaining lock time, if the account is locked at {@code now}. */
    public static Optional<Duration> remainingLock(State state, Instant now) {
        if (state.lockedUntil() == null || !now.isBefore(state.lockedUntil())) {
            return Optional.empty();
        }
        return Optional.of(Duration.between(now, state.lockedUntil()));
    }

    /** State after one more failed attempt at {@code now}. */
    public static State afterFailure(State state, Instant now) {
        boolean windowOpen = state.windowStart() != null
                && now.isBefore(state.windowStart().plus(FAILURE_WINDOW));
        int failures = windowOpen ? state.failedCount() + 1 : 1;
        Instant windowStart = windowOpen ? state.windowStart() : now;
        if (failures >= MAX_FAILURES) {
            return new State(0, null, now.plus(LOCK_DURATION));
        }
        return new State(failures, windowStart, null);
    }

    public static State cleared() {
        return new State(0, null, null);
    }

    /** Persisted lockout columns of {@code users}. */
    public record State(int failedCount, Instant windowStart, Instant lockedUntil) {
    }
}
