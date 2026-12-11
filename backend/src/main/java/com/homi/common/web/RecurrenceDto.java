package com.homi.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.homi.common.time.Recurrence;
import com.homi.common.time.RecurrenceType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.annotation.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * API.md §7.1 {@code Recurrence} on the wire, shared by tasks and chores. Field/type consistency
 * is checked by the service so it can report the exact field. Fields that do not apply to the type
 * are omitted (API.md §7.1: {@code weekdays} only for {@code WEEKLY}, and so on).
 */
@Schema(name = "Recurrence")
public record RecurrenceDto(
        @NotNull RecurrenceType type,
        @Nullable @JsonInclude(JsonInclude.Include.NON_NULL) @Size(max = 7) List<Weekday> weekdays,
        @Nullable @JsonInclude(JsonInclude.Include.NON_NULL) Integer monthDay,
        @Nullable @JsonInclude(JsonInclude.Include.NON_NULL) Integer intervalDays) {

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
