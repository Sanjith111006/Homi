package com.homi.recipes.domain;

import java.util.List;

/**
 * Result of matching one recipe against the pantry (FR-COOK-03 to FR-COOK-07).
 *
 * @param matchScore       0–100, rounded down so 100 always means "everything available"
 * @param missingEssential names of essential ingredients that are missing or not enough
 */
public record RecipeMatch(
        int matchScore,
        List<String> missingEssential,
        boolean usesExpiringItems,
        int availableCount,
        int requiredCount,
        List<IngredientAvailability> availability) {

    /** FR-COOK-10: recipes below this match score are hidden unless "show all" is chosen. */
    public static final int DEFAULT_MIN_MATCH_SCORE = 40;

    public RecipeMatch {
        missingEssential = List.copyOf(missingEssential);
        availability = List.copyOf(availability);
    }

    public boolean hasAllEssentials() {
        return missingEssential.isEmpty();
    }

    public boolean isShownByDefault() {
        return matchScore >= DEFAULT_MIN_MATCH_SCORE;
    }
}
