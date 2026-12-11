package com.homi.pantry.application;

import java.time.LocalDate;
import java.util.UUID;

/**
 * A batch with stock expires within {@link com.homi.pantry.domain.PantryStatusRules#EXPIRING_SOON_DAYS}
 * days (API.md §9.2, PRD §R6). Published by the daily expiry check once per batch per household
 * day; rule R6 de-duplicates by batch so a restart that repeats a day sends nothing twice.
 */
public record PantryItemExpiringSoon(UUID householdId, UUID pantryItemId, UUID batchId, LocalDate expiryDate) {
}
