package com.homi.household.domain.events;

import com.homi.common.events.DomainEvent;
import java.util.UUID;

/**
 * A user left or was removed from a household (API.md §9.2). Published inside the transaction so
 * modules holding personal data (tasks, wardrobe) can delete it in the same transaction
 * (DATABASE.md §5.1).
 */
public record MemberRemoved(UUID householdId, UUID userId) implements DomainEvent {
}
