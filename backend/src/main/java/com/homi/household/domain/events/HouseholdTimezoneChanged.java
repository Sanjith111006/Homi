package com.homi.household.domain.events;

import com.homi.common.events.DomainEvent;
import java.util.UUID;

/**
 * The Owner changed the household timezone (FR-HH-07). Published inside the transaction so
 * modules can recompute reminder instants in the same transaction (API.md §8.3).
 */
public record HouseholdTimezoneChanged(UUID householdId) implements DomainEvent {
}
