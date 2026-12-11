package com.homi.homecare.domain;

import com.homi.common.time.Recurrence;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Pure date rules for chores (FR-CHORE-02, FR-CHORE-03, DATABASE.md §4.4). */
public final class ChoreSchedule {

    /** Occurrences exist for today and the next 6 days (the "This week" view, FR-CHORE-04). */
    public static final int GENERATION_DAYS = 7;
    /** API.md §8.5: a reschedule may move an occurrence up to 14 days ahead. */
    public static final int MAX_RESCHEDULE_DAYS = 14;
    /** API.md §8.5: the board shows at most a 14-day range. */
    public static final int MAX_RANGE_DAYS = 14;

    private ChoreSchedule() {
    }

    /** Dates from {@code today} to {@code today + 6} on which the chore occurs. */
    public static List<LocalDate> datesToGenerate(Recurrence recurrence, LocalDate startDate, LocalDate today) {
        List<LocalDate> dates = new ArrayList<>();
        for (int i = 0; i < GENERATION_DAYS; i++) {
            LocalDate date = today.plusDays(i);
            if (recurrence.occursOn(date, startDate)) {
                dates.add(date);
            }
        }
        return dates;
    }

    /** Missed occurrences, and pending ones whose date or time has passed, are overdue. */
    public static boolean isOverdue(OccurrenceStatus status, LocalDate dueDate, LocalTime dueTime, LocalDateTime now) {
        if (status == OccurrenceStatus.MISSED) {
            return true;
        }
        if (status != OccurrenceStatus.PENDING) {
            return false;
        }
        return dueDate.isBefore(now.toLocalDate())
                || (dueDate.equals(now.toLocalDate()) && dueTime != null && dueTime.isBefore(now.toLocalTime()));
    }

    /** FR-CHORE-03: after 23:59 on its due date, an uncompleted occurrence is Missed. */
    public static OccurrenceStatus openStatus(LocalDate dueDate, LocalDate today) {
        return dueDate.isBefore(today) ? OccurrenceStatus.MISSED : OccurrenceStatus.PENDING;
    }

    /** "Chore due" reminder instant: the due time in the household timezone, or none without a time. */
    public static Instant remindAt(LocalDate dueDate, LocalTime dueTime, ZoneId zone) {
        return dueTime == null ? null : dueDate.atTime(dueTime).atZone(zone).toInstant();
    }
}
