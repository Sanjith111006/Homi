package com.homi.devices.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** US-82: schedules run at a household-local time on chosen weekdays. */
class ScheduleTimesTest {

    private static final ZoneId KOLKATA = ZoneId.of("Asia/Kolkata");
    /** Thursday 10 December 2026, 13:30 in Kolkata. */
    private static final Instant NOW = Instant.parse("2026-12-10T08:00:00Z");

    @Test
    void laterTodayWhenTheTimeHasNotPassed() {
        assertThat(ScheduleTimes.nextRun(LocalTime.of(19, 0), EnumSet.allOf(DayOfWeek.class), KOLKATA, NOW))
                .isEqualTo(Instant.parse("2026-12-10T13:30:00Z"));
    }

    @Test
    void tomorrowWhenTheTimeHasPassed() {
        assertThat(ScheduleTimes.nextRun(LocalTime.of(7, 0), EnumSet.allOf(DayOfWeek.class), KOLKATA, NOW))
                .isEqualTo(Instant.parse("2026-12-11T01:30:00Z"));
    }

    @Test
    void exactlyNowIsNotDueAgain() {
        assertThat(ScheduleTimes.nextRun(LocalTime.of(13, 30), Set.of(DayOfWeek.THURSDAY), KOLKATA, NOW))
                .isEqualTo(Instant.parse("2026-12-17T08:00:00Z"));
    }

    @Test
    void skipsToTheNextChosenWeekday() {
        assertThat(ScheduleTimes.nextRun(LocalTime.of(9, 0), Set.of(DayOfWeek.MONDAY), KOLKATA, NOW))
                .isEqualTo(Instant.parse("2026-12-14T03:30:00Z"));
    }

    @Test
    void aTimeSkippedByDaylightSavingRunsJustAfterIt() {
        ZoneId newYork = ZoneId.of("America/New_York");
        // 8 March 2026: 02:00–03:00 does not exist in New York.
        Instant before = Instant.parse("2026-03-08T05:00:00Z");

        assertThat(ScheduleTimes.nextRun(LocalTime.of(2, 30), Set.of(DayOfWeek.SUNDAY), newYork, before))
                .isEqualTo(Instant.parse("2026-03-08T07:30:00Z"));
    }
}
