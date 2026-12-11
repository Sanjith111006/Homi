package com.homi.homecare.application;

import com.homi.common.time.Recurrence;
import com.homi.homecare.domain.ChoreCategory;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Writable chore fields (API.md §7.4). {@code null} = absent (unchanged on PATCH, default on
 * create); for nullable fields {@code Optional.empty()} clears the value.
 */
public record ChoreChanges(String title, ChoreCategory category, Recurrence recurrence, LocalDate startDate,
                           Optional<LocalTime> dueTime, Optional<UUID> assigneeUserId, Boolean active) {
}
