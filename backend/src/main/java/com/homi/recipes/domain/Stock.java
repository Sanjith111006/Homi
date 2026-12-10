package com.homi.recipes.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * What the household has of one recipe ingredient, already expressed in the recipe line's unit
 * by the pantry module ({@code PantryQueryService}, API.md §9.1).
 */
public sealed interface Stock {

    /** A household pantry staple, always treated as available (FR-COOK-04). */
    record Staple() implements Stock { }

    /** Not in the pantry at all. */
    record None() implements Stock { }

    /** In the pantry, in a unit that cannot be converted to the recipe's unit (FR-PAN-03). */
    record UnitMismatch() implements Stock { }

    /** In the pantry; {@code amount} is in the recipe line's unit. */
    record Amount(BigDecimal amount) implements Stock {
        public Amount {
            Objects.requireNonNull(amount);
        }
    }

    static Stock staple() {
        return new Staple();
    }

    static Stock none() {
        return new None();
    }

    static Stock unitMismatch() {
        return new UnitMismatch();
    }

    static Stock of(BigDecimal amount) {
        return new Amount(amount);
    }
}
