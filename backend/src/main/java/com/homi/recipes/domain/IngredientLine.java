package com.homi.recipes.domain;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * One recipe ingredient prepared for matching.
 *
 * @param needed         quantity for the requested servings, in the recipe line's unit
 * @param isExpiringSoon the pantry holds a batch of this ingredient expiring within 2 days
 */
public record IngredientLine(
        UUID ingredientId, String name, BigDecimal needed, boolean isEssential, Stock stock, boolean isExpiringSoon) {

    public IngredientLine {
        Objects.requireNonNull(ingredientId);
        Objects.requireNonNull(name);
        Objects.requireNonNull(needed);
        Objects.requireNonNull(stock);
        if (needed.signum() <= 0) {
            throw new IllegalArgumentException("Needed quantity must be positive");
        }
    }
}
