package com.homi.household.domain.events;

import com.homi.common.events.DomainEvent;
import java.util.UUID;

/** A user joined a household (API.md §9.2). Delivered after commit. */
public record MemberJoined(UUID householdId, UUID userId) implements DomainEvent {
}
