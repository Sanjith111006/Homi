package com.homi.recipes.application;

import java.math.BigDecimal;
import java.util.List;

import com.homi.pantry.application.Unit;
import com.homi.recipes.domain.Cuisine;
import com.homi.recipes.domain.Diet;
import com.homi.recipes.domain.Difficulty;

/**
 * Port to the AI provider that suggests new recipes (ADR 0032, ARCHITECTURE.md §12). Its output is
 * untrusted: {@link RecipeIdeaService} validates it, and nothing is saved until the user chooses to.
 */
public interface RecipeIdeaGenerator {

    /** Slow outside call: never call it inside a transaction. */
    List<Draft> suggest(Prompt prompt) throws IdeasUnavailableException;

    /**
     * What the provider is told. Never names, emails or IDs of people.
     *
     * @param wish           what the user typed, or null
     * @param catalogue      ingredient names with their unit, such as {@code Tomato (G)}
     * @param inPantry       names of the ingredients in stock
     * @param expiringSoon   the ones in stock to use first
     * @param existingTitles built-in recipes and earlier ideas not to repeat
     */
    record Prompt(String wish, MealType mealType, Diet diet, Integer maxPrepMinutes, List<String> cuisines,
            List<String> catalogue, List<String> inPantry, List<String> expiringSoon, List<String> existingTitles) {
    }

    record Draft(String name, String description, Cuisine cuisine, Diet diet, List<MealType> mealTypes,
            int prepMinutes, Difficulty difficulty, int servings, List<String> steps, List<DraftLine> ingredients) {
    }

    record DraftLine(String name, BigDecimal quantity, Unit unit, boolean isEssential) {
    }

    /** Not set up, timed out, refused or answered with something unusable. */
    class IdeasUnavailableException extends Exception {

        public IdeasUnavailableException(String message) {
            super(message);
        }

        public IdeasUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
