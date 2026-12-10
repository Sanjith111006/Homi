package com.homi.tasks.application;

import java.time.LocalDate;
import java.time.LocalTime;

/** API.md §7.4 {@code RescheduleOptions}; {@code laterToday} is {@code null} when no slot is left (FR-INT-05). */
public record RescheduleOptions(Slot laterToday, Slot tomorrow) {

    public record Slot(LocalDate dueDate, LocalTime dueTime) {
    }
}
