package com.homi.recipes.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Scales recipe quantities linearly with servings (FR-COOK-08). Pure. */
public final class ServingsScaler {

    public static final int MIN_SERVINGS = 1;
    public static final int MAX_SERVINGS = 20;

    /** Same precision as stored quantities (DR-02). */
    private static final int QUANTITY_SCALE = 3;

    private ServingsScaler() {
    }

    public static BigDecimal scale(BigDecimal baseQuantity, int baseServings, int targetServings) {
        Objects.requireNonNull(baseQuantity);
        requireServings(baseServings);
        requireServings(targetServings);
        return baseQuantity.multiply(BigDecimal.valueOf(targetServings))
                .divide(BigDecimal.valueOf(baseServings), QUANTITY_SCALE, RoundingMode.HALF_UP);
    }

    private static void requireServings(int servings) {
        if (servings < MIN_SERVINGS || servings > MAX_SERVINGS) {
            throw new IllegalArgumentException("Servings must be between 1 and 20");
        }
    }
}
