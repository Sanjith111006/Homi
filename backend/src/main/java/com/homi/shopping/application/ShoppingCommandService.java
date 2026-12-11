package com.homi.shopping.application;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

import com.homi.pantry.application.Unit;
import com.homi.shopping.domain.ShoppingSource;

/**
 * The shopping module's public command interface (API.md §9.1), used by rules R1 and R2 in
 * {@code intelligence} and by {@code recipes} when a meal plan is cancelled. Runs in the
 * caller's transaction.
 */
public interface ShoppingCommandService {

    /**
     * Adds an item, or merges into the open line for the same ingredient or name (FR-SHOP-03),
     * keeping every source. A {@code sourceKey} that was already used is ignored, so rules are
     * idempotent.
     */
    AddOutcome addOrMerge(UUID householdId, UUID userId, AddRequest request);

    /** Removes a cancelled meal plan's contributions from unbought items; items left without sources are deleted. */
    void removeMealPlanContributions(UUID householdId, UUID mealPlanId);

    long countOpen(UUID householdId);

    /**
     * Exactly one of {@code ingredientId} and {@code customName}. {@code quantity} and {@code unit}
     * are optional but given together. {@code mealPlanId} is given exactly for {@code RECIPE}.
     */
    record AddRequest(UUID ingredientId, String customName, BigDecimal quantity, Unit unit, ShoppingSource source,
            UUID mealPlanId, String sourceKey) {

        public AddRequest {
            Objects.requireNonNull(source);
            if ((ingredientId == null) == (customName == null)) {
                throw new IllegalArgumentException("Give exactly one of ingredientId and customName");
            }
            if ((quantity == null) != (unit == null)) {
                throw new IllegalArgumentException("Quantity and unit are given together");
            }
        }

        public static AddRequest ingredient(UUID ingredientId, BigDecimal quantity, Unit unit, ShoppingSource source,
                UUID mealPlanId, String sourceKey) {
            return new AddRequest(ingredientId, null, quantity, unit, source, mealPlanId, sourceKey);
        }
    }

    /** {@code created}: a new line ({@code 201}); otherwise merged ({@code 200}) or skipped. */
    record AddOutcome(UUID shoppingItemId, Result result) {

        public enum Result {
            CREATED, MERGED,
            /** The source key was already used; nothing changed. */
            ALREADY_ADDED
        }
    }
}
