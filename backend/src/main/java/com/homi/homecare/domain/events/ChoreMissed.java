package com.homi.homecare.domain.events;

import com.homi.common.events.DomainEvent;
import java.util.UUID;

/**
 * An occurrence was not completed by the end of its due date (FR-CHORE-03, API.md §9.2). Published
 * by the daily job; listeners (R11) react after commit. {@code assigneeUserId} is null if unassigned.
 */
public record ChoreMissed(UUID householdId, UUID occurrenceId, UUID choreId, UUID assigneeUserId)
        implements DomainEvent {
}
