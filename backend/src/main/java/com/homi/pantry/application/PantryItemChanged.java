package com.homi.pantry.application;

import java.math.BigDecimal;
import java.util.UUID;

import com.homi.pantry.domain.Unit;

/** Published in the transaction after any quantity change (API.md §9.2). IDs and values only. */
public record PantryItemChanged(UUID householdId, UUID pantryItemId, UUID ingredientId, BigDecimal newTotal,
        Unit unit, UUID actionBatchId) {
}
