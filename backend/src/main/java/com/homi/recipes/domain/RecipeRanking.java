package com.homi.recipes.domain;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Ranks matched recipes for the recipe list (FR-COOK-05, FR-COOK-10). Pure. */
public final class RecipeRanking {

    /** A recipe with the attributes the ranking needs. */
    public record RankedRecipe(UUID recipeId, String name, int prepMinutes, RecipeMatch match) {

        public RankedRecipe {
            Objects.requireNonNull(recipeId);
            Objects.requireNonNull(name);
            Objects.requireNonNull(match);
        }
    }

    /**
     * FR-COOK-05 order: all essentials present first; higher match score; uses expiring items;
     * shorter prep time. Name and ID break remaining ties so pages are stable.
     */
    public static final Comparator<RankedRecipe> ORDER = Comparator
            .comparing((RankedRecipe recipe) -> !recipe.match().hasAllEssentials())
            .thenComparing(recipe -> recipe.match().matchScore(), Comparator.reverseOrder())
            .thenComparing(recipe -> !recipe.match().usesExpiringItems())
            .thenComparingInt(RankedRecipe::prepMinutes)
            .thenComparing(RankedRecipe::name, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(RankedRecipe::recipeId);

    private RecipeRanking() {
    }

    /** Sorts the recipes; unless {@code showAll}, drops those below the default match threshold. */
    public static List<RankedRecipe> rank(Collection<RankedRecipe> recipes, boolean showAll) {
        return recipes.stream()
                .filter(recipe -> showAll || recipe.match().isShownByDefault())
                .sorted(ORDER)
                .toList();
    }
}
