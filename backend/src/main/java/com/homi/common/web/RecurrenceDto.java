package com.homi.common.web;

import com.homi.common.time.Recurrence;
import com.homi.common.time.RecurrenceType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * API.md §7.1 {@code Recurrence} on the wire, shared by tasks and chores. Field/type consistency
 * is checked by the service so it can report the exact field.
 */
public record RecurrenceDto(
        @NotNull RecurrenceType type,
        @Size(max = 7) List<Weekday> weekdays,
        Integer monthDay,
        Integer intervalDays) {

    /** Weekday names on the wire (API.md §7.1). */
    public enum Weekday {
        MON, TUE, WED, THU, FRI, SAT, SUN;

        DayOfWeek toDayOfWeek() {
            return DayOfWeek.of(ordinal() + 1);
        }

        static Weekday of(DayOfWeek day) {
            return values()[day.getValue() - 1];
        }
    }

    public Recurrence toDomain() {
        return new Recurrence(type,
                weekdays == null ? null
                        : weekdays.stream().map(Weekday::toDayOfWeek).collect(Collectors.toSet()),
                monthDay, intervalDays);
    }

    public static RecurrenceDto from(Recurrence recurrence) {
        List<Weekday> days = recurrence.weekdays().stream()
                .sorted(Comparator.naturalOrder())
                .map(Weekday::of)
                .toList();
        return new RecurrenceDto(recurrence.type(), recurrence.type() == RecurrenceType.WEEKLY ? days : null,
                recurrence.monthDay(), recurrence.intervalDays());
    }
}
