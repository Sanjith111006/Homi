package com.homi.pantry.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

import com.homi.pantry.domain.PantryChangeReason;
import com.homi.pantry.domain.StorageLocation;
import com.homi.pantry.domain.Unit;

/**
 * The pantry module's public command interface (API.md §9.1), used by rules R5 (cooked) and R9
 * (shopping) in {@code intelligence}. Runs in the caller's transaction. Every change is logged
 * (FR-PAN-08) and publishes {@link PantryItemChanged}, and {@link PantryItemLowStock} when a
 * decrease crosses the threshold.
 */
public interface PantryCommandService {

    /**
     * Adds stock, creating the pantry item if needed and merging into the batch with the same
     * expiry date (FR-PAN-04).
     *
     * @throws com.homi.common.error.HomiException {@code NOT_FOUND} for an ingredient the household
     *         cannot see, {@code UNIT_INCOMPATIBLE} when the unit cannot be converted to the item's
     *         unit, {@code VALIDATION_FAILED} for a non-positive quantity or an expiry date outside
     *         today − 30 days to today + 5 years
     */
    StockChange addStock(UUID householdId, UUID userId, AddStock command, LocalDate today);

    /**
     * Deducts from the earliest-expiring batches first (FR-PAN-07), clamping at zero. Never
     * throws for missing stock: rule R5 deducts what it can and reports the rest.
     */
    Deduction deduct(UUID householdId, UUID userId, UUID ingredientId, BigDecimal quantity, Unit unit,
            PantryChangeReason reason, UUID actionBatchId, LocalDate today);

    /**
     * @param lowStockThreshold optional; for a new item defaults to the ingredient's default threshold
     * @param storageLocation   optional
     */
    record AddStock(UUID ingredientId, BigDecimal quantity, Unit unit, LocalDate expiryDate,
            PantryChangeReason reason, UUID actionBatchId, BigDecimal lowStockThreshold,
            StorageLocation storageLocation) {

        public AddStock {
            Objects.requireNonNull(ingredientId);
            Objects.requireNonNull(quantity);
            Objects.requireNonNull(unit);
            Objects.requireNonNull(reason);
        }
    }

    /** @param itemCreated a new pantry item was created ({@code 201}); otherwise merged ({@code 200}) */
    record StockChange(UUID pantryItemId, UUID ingredientId, BigDecimal newTotal, Unit unit, boolean itemCreated) {
    }

    /** Amounts are in the pantry item's unit; null when not in the pantry. */
    record Deduction(UUID ingredientId, UUID pantryItemId, Outcome outcome, BigDecimal deducted,
            BigDecimal shortfall, BigDecimal newTotal, Unit unit) {

        public enum Outcome {
            DEDUCTED,
            /** Less stock than requested; deducted to zero (PRD §13.3). */
            CLAMPED,
            NOT_IN_PANTRY,
            UNIT_INCOMPATIBLE
        }
    }
}
