package com.homi.devices.domain;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Set;

/** When a device schedule runs next (US-82): pure, in the household timezone. */
public final class ScheduleTimes {

    private ScheduleTimes() {
    }

    /**
     * The first {@code timeOfDay} on one of {@code days}, in {@code zone}, strictly after
     * {@code after}. A local time skipped by a clock change runs at the first valid time after it.
     */
    public static Instant nextRun(LocalTime timeOfDay, Set<DayOfWeek> days, ZoneId zone, Instant after) {
        if (days.isEmpty()) {
            throw new IllegalArgumentException("At least one weekday is required");
        }
        LocalDate date = LocalDate.ofInstant(after, zone);
        // 8 days: today may be too late, and the same weekday next week is then the answer.
        for (int offset = 0; offset <= 7; offset++) {
            LocalDate candidate = date.plusDays(offset);
            if (!days.contains(candidate.getDayOfWeek())) {
                continue;
            }
            Instant run = ZonedDateTime.of(candidate, timeOfDay, zone).toInstant();
            if (run.isAfter(after)) {
                return run;
            }
        }
        throw new IllegalStateException("No run found within 8 days");
    }
}
