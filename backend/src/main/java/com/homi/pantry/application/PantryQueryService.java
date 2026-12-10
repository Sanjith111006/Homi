package com.homi.pantry.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.homi.pantry.domain.Unit;

/**
 * The pantry module's public read interface (API.md §9.1), used by {@code recipes} and
 * {@code intelligence}. Every operation takes the household ID explicitly and returns read
 * models, never entities.
 */
public interface PantryQueryService {

    /**
     * Stock of each requested ingredient, converted to the requested unit (FR-PAN-03). Ingredients
     * not in the pantry are returned as {@link StockState#NOT_IN_PANTRY}.
     */
    Map<UUID, IngredientStock> stockFor(UUID householdId, Map<UUID, Unit> requestedUnits, LocalDate today);

    /** Batches with stock that expire from {@code today} to {@code today + days}, soonest first. */
    List<ExpiringBatch> expiringWithin(UUID householdId, int days, LocalDate today);

    /** Items whose total is at or below their low-stock threshold, out-of-stock items included (FR-PAN-05). */
    List<LowStockItem> lowStockItems(UUID householdId);

    enum StockState {
        /** In the pantry; {@code amount} is in the requested unit. */
        AVAILABLE,
        /** In the pantry in a unit that cannot be converted to the requested one. */
        UNIT_MISMATCH,
        NOT_IN_PANTRY
    }

    /**
     * @param amount         total in the requested unit when {@code AVAILABLE} (may be zero), otherwise null
     * @param isExpiringSoon a batch with stock expires within 2 days (FR-PAN-05)
     */
    record IngredientStock(UUID ingredientId, StockState state, BigDecimal amount, boolean isExpiringSoon) {

        public IngredientStock {
            Objects.requireNonNull(ingredientId);
            Objects.requireNonNull(state);
            if ((state == StockState.AVAILABLE) != (amount != null)) {
                throw new IllegalArgumentException("Amount is set exactly when the stock is available");
            }
        }
    }

    record ExpiringBatch(UUID pantryItemId, UUID ingredientId, UUID batchId, BigDecimal quantity, Unit unit,
            LocalDate expiryDate) {
    }

    record LowStockItem(UUID pantryItemId, UUID ingredientId, BigDecimal total, BigDecimal threshold, Unit unit) {
    }
}
