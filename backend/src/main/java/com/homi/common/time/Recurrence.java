package com.homi.common.time;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * A recurrence rule shared by tasks and chores (FR-TASK-03, FR-CHORE-01, API.md §7.1
 * {@code Recurrence}). Pure calendar logic: no Spring, no database, no module knowledge.
 *
 * @param weekdays     only for {@code WEEKLY}, 1–7 days
 * @param monthDay     only for {@code MONTHLY}, 1–31; short months use their last day
 * @param intervalDays only for {@code EVERY_N_DAYS}, 2–365
 */
public record Recurrence(RecurrenceType type, Set<DayOfWeek> weekdays, Integer monthDay, Integer intervalDays) {

    public static final Recurrence NONE = new Recurrence(RecurrenceType.NONE, Set.of(), null, null);
    static final int MIN_INTERVAL_DAYS = 2;
    static final int MAX_INTERVAL_DAYS = 365;

    public Recurrence {
        Objects.requireNonNull(type);
        weekdays = weekdays == null || weekdays.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(weekdays));
    }

    public static Recurrence daily() {
        return new Recurrence(RecurrenceType.DAILY, Set.of(), null, null);
    }

    public boolean isRecurring() {
        return type != RecurrenceType.NONE;
    }

    /**
     * Name of the invalid field ({@code weekdays}, {@code monthDay} or {@code intervalDays}), if the
     * fields do not match the type. Mirrors {@code ck_tasks__recurrence_fields}.
     */
    public Optional<String> invalidField() {
        boolean weekly = type == RecurrenceType.WEEKLY;
        boolean monthly = type == RecurrenceType.MONTHLY;
        boolean everyN = type == RecurrenceType.EVERY_N_DAYS;
        if (weekly == weekdays.isEmpty()) {
            return Optional.of("weekdays");
        }
        if (monthly != (monthDay != null) || (monthly && (monthDay < 1 || monthDay > 31))) {
            return Optional.of("monthDay");
        }
        if (everyN != (intervalDays != null)
                || (everyN && (intervalDays < MIN_INTERVAL_DAYS || intervalDays > MAX_INTERVAL_DAYS))) {
            return Optional.of("intervalDays");
        }
        return Optional.empty();
    }

    /** The first occurrence date strictly after {@code date}. */
    public LocalDate nextAfter(LocalDate date) {
        return switch (type) {
            case NONE -> throw new IllegalStateException("A non-recurring task has no next occurrence");
            case DAILY -> date.plusDays(1);
            case EVERY_N_DAYS -> date.plusDays(intervalDays);
            case WEEKLY -> nextWeekday(date);
            case MONTHLY -> nextMonthDay(date);
        };
    }

    /**
     * The first occurrence after {@code dueDate} that is not before {@code today}, so missed
     * occurrences do not pile up (FR-TASK-04).
     */
    public LocalDate nextOnOrAfter(LocalDate dueDate, LocalDate today) {
        LocalDate next = nextAfter(dueDate);
        while (next.isBefore(today)) {
            next = nextAfter(next);
        }
        return next;
    }

    /** Whether the rule produces an occurrence on {@code date}, counting from {@code start} (FR-CHORE-02). */
    public boolean occursOn(LocalDate date, LocalDate start) {
        if (date.isBefore(start)) {
            return false;
        }
        return switch (type) {
            case NONE -> date.equals(start);
            case DAILY -> true;
            case WEEKLY -> weekdays.contains(date.getDayOfWeek());
            case MONTHLY -> date.equals(onMonthDay(YearMonth.from(date)));
            case EVERY_N_DAYS -> ChronoUnit.DAYS.between(start, date) % intervalDays == 0;
        };
    }

    /** Monday = 1 … Sunday = 64 ({@code tasks.recurrence_weekdays}). */
    public Short weekdayMask() {
        if (weekdays.isEmpty()) {
            return null;
        }
        int mask = 0;
        for (DayOfWeek day : weekdays) {
            mask |= 1 << (day.getValue() - 1);
        }
        return (short) mask;
    }

    public static Set<DayOfWeek> weekdaysFromMask(Short mask) {
        if (mask == null) {
            return Set.of();
        }
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            if ((mask & (1 << (day.getValue() - 1))) != 0) {
                days.add(day);
            }
        }
        return days;
    }

    private LocalDate nextWeekday(LocalDate date) {
        LocalDate candidate = date.plusDays(1);
        while (!weekdays.contains(candidate.getDayOfWeek())) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    private LocalDate nextMonthDay(LocalDate date) {
        LocalDate sameMonth = onMonthDay(YearMonth.from(date));
        return sameMonth.isAfter(date) ? sameMonth : onMonthDay(YearMonth.from(date).plusMonths(1));
    }

    private LocalDate onMonthDay(YearMonth month) {
        return month.atDay(Math.min(monthDay, month.lengthOfMonth()));
    }
}
