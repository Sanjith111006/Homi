package com.homi.accounts.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LoginLockoutTest {

    private static final Instant T0 = Instant.parse("2026-12-10T08:00:00Z");

    @Test
    void locksFor15MinutesOnTheFifthFailureWithin15Minutes_FR_ACC_05() {
        LoginLockout.State state = LoginLockout.cleared();
        for (int i = 0; i < 4; i++) {
            state = LoginLockout.afterFailure(state, T0.plusSeconds(i * 60L));
            assertThat(state.lockedUntil()).isNull();
        }

        state = LoginLockout.afterFailure(state, T0.plusSeconds(240));

        assertThat(state.lockedUntil()).isEqualTo(T0.plusSeconds(240).plus(Duration.ofMinutes(15)));
        assertThat(LoginLockout.remainingLock(state, T0.plusSeconds(300))).contains(Duration.ofSeconds(840));
    }

    @Test
    void startsANewWindowWhenFailuresAreMoreThan15MinutesApart_FR_ACC_05() {
        LoginLockout.State state = LoginLockout.cleared();
        for (int i = 0; i < 4; i++) {
            state = LoginLockout.afterFailure(state, T0);
        }

        state = LoginLockout.afterFailure(state, T0.plus(Duration.ofMinutes(15)));

        assertThat(state.failedCount()).isEqualTo(1);
        assertThat(state.lockedUntil()).isNull();
    }

    @Test
    void lockEndsExactlyWhenTheLockPeriodEnds() {
        LoginLockout.State locked = new LoginLockout.State(0, null, T0);

        assertThat(LoginLockout.remainingLock(locked, T0)).isEmpty();
        assertThat(LoginLockout.remainingLock(locked, T0.minusSeconds(1))).contains(Duration.ofSeconds(1));
        assertThat(LoginLockout.remainingLock(LoginLockout.cleared(), T0)).isEmpty();
    }
}
