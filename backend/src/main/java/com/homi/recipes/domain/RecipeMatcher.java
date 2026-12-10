package com.homi.recipes.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Computes the match score, missing essentials and expiring-item usage of a recipe
 * (FR-COOK-03, FR-COOK-04, FR-COOK-07; ARCHITECTURE.md §8.4). Pure: no Spring or database access.
 */
public final class RecipeMatcher {

    private static final int FULL_SCORE = 100;

    private RecipeMatcher() {
    }

    public static RecipeMatch match(Collection<IngredientLine> lines) {
        List<IngredientAvailability> availability = new ArrayList<>(lines.size());
        List<String> missingEssential = new ArrayList<>();
        int availableCount = 0;
        boolean usesExpiringItems = false;

        for (IngredientLine line : lines) {
            AvailabilityState state = stateOf(line);
            availability.add(new IngredientAvailability(line.ingredientId(), line.name(), state, line.isEssential()));
            if (state.countsAsAvailable()) {
                availableCount++;
            } else if (line.isEssential()) {
                missingEssential.add(line.name());
            }
            usesExpiringItems |= line.isExpiringSoon();
        }

        int requiredCount = lines.size();
        int matchScore = requiredCount == 0 ? 0 : availableCount * FULL_SCORE / requiredCount;
        return new RecipeMatch(matchScore, missingEssential, usesExpiringItems, availableCount, requiredCount, availability);
    }

    static AvailabilityState stateOf(IngredientLine line) {
        return switch (line.stock()) {
            case Stock.Staple staple -> AvailabilityState.STAPLE;
            case Stock.None none -> AvailabilityState.MISSING;
            case Stock.UnitMismatch mismatch -> AvailabilityState.CHECK_QUANTITY;
            case Stock.Amount amount -> stateOfAmount(amount, line);
        };
    }

    private static AvailabilityState stateOfAmount(Stock.Amount stock, IngredientLine line) {
        if (stock.amount().signum() <= 0) {
            return AvailabilityState.MISSING;
        }
        return stock.amount().compareTo(line.needed()) >= 0 ? AvailabilityState.AVAILABLE : AvailabilityState.NOT_ENOUGH;
    }
}
