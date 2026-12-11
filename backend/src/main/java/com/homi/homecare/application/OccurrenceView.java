package com.homi.homecare.application;

import com.homi.common.web.UserRef;
import com.homi.homecare.domain.ChoreCategory;
import com.homi.homecare.domain.OccurrenceStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** API.md §7.4 {@code ChoreOccurrence}. */
public record OccurrenceView(UUID id, UUID choreId, String title, ChoreCategory category, LocalDate dueDate,
                             LocalTime dueTime, LocalDate scheduledDate, UserRef assignee, OccurrenceStatus status,
                             boolean isOverdue, UserRef completedBy, Instant completedAt, boolean canComplete) {
}
