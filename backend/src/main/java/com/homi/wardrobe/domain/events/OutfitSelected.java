package com.homi.wardrobe.domain.events;

import com.homi.common.events.DomainEvent;
import java.time.LocalDate;
import java.util.UUID;

/**
 * The user chose an outfit with "Wear today" (FR-WARD-06, API.md §9.2). Delivered after commit;
 * rule R10 offers an "Iron outfit" task.
 *
 * @param wornOn household-local date
 */
public record OutfitSelected(UUID householdId, UUID userId, UUID outfitId, LocalDate wornOn) implements DomainEvent {
}
