package com.homi.pantry.application;

import java.math.BigDecimal;
import java.util.UUID;

import com.homi.pantry.domain.Unit;

/**
 * Published in the transaction when a decrease takes an item from above its low-stock threshold
 * to at or below it (FR-PAN-05). Rule R1 adds it to the shopping list (API.md §9.2–9.3).
 */
public record PantryItemLowStock(UUID householdId, UUID pantryItemId, UUID ingredientId, BigDecimal total,
        BigDecimal threshold, Unit unit, UUID actionBatchId) {
}
