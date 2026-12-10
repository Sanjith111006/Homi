package com.homi.common.events;

import java.util.UUID;

/**
 * Marker for events published by business modules (ARCHITECTURE.md §4.4, API.md §9.2). Payloads
 * carry IDs and values only, never names, emails or tokens.
 */
public interface DomainEvent {

    UUID householdId();
}
