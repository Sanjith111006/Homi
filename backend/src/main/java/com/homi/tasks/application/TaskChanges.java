package com.homi.tasks.application;

import com.homi.tasks.domain.Priority;
import com.homi.tasks.domain.Recurrence;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Writable task fields for create and PATCH (API.md §7.4). A {@code null} field is absent
 * (unchanged on PATCH, default on create). For nullable fields, {@code Optional.empty()} means
 * an explicit JSON {@code null}: clear the value.
 */
public record TaskChanges(String title, Optional<String> notes, Optional<LocalDate> dueDate,
                          Optional<LocalTime> dueTime, Priority priority, Optional<Integer> reminderOffsetMinutes,
                          Recurrence recurrence, List<StepInput> steps) {

    /** A step in its new position: existing steps keep their {@code id}; new steps have none. */
    public record StepInput(UUID id, String title) {
    }

    /** PATCH scope for recurring tasks (API.md §8.4). */
    public enum Scope { THIS, FUTURE }

    /** DELETE scope for recurring tasks (API.md §8.4). */
    public enum DeleteScope { THIS, SERIES }
}
