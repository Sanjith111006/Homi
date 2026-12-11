package com.homi.homecare.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Public read interface of the homecare module (API.md §9.1), used by intelligence for What's
 * Next and the Morning Briefing. "For a user" means occurrences assigned to that user.
 */
public interface ChoreQueryService {

    /** Pending occurrences assigned to the user that are due on {@code now}'s date. */
    List<ChoreSummary> findDueToday(UUID householdId, UUID userId, LocalDateTime now);

    /** Occurrences assigned to the user that are overdue at {@code now}: missed, or past their date or time. */
    List<ChoreSummary> findOverdue(UUID householdId, UUID userId, LocalDateTime now);

    /** Occurrences assigned to the user that were missed on {@code date} (briefing "missed yesterday"). */
    List<ChoreSummary> findMissedOn(UUID householdId, UUID userId, LocalDate date);

    record ChoreSummary(UUID occurrenceId, UUID choreId, String title, LocalDate dueDate, LocalTime dueTime,
                        String status) {
    }
}
