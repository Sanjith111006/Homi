package com.homi.shopping.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.homi.pantry.application.Unit;

/**
 * Published in the transaction by Done shopping (FR-SHOP-04, API.md §9.2). Rule R9 adds the
 * items to the pantry. Free-text items the user did not choose to add are only removed from the list.
 */
public record ShoppingCompleted(UUID householdId, UUID userId, List<Item> items, UUID actionBatchId) {

    public ShoppingCompleted {
        items = List.copyOf(items);
    }

    public record Item(UUID ingredientId, BigDecimal quantity, Unit unit, LocalDate expiryDate) {
    }
}
