package com.homi.recipes.application;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.homi.recipes.application.RecipeViews.RecipeCard;
import com.homi.recipes.domain.MealType;

/** The recipes module's public read interface (API.md §9.1), used by {@code intelligence}. */
public interface RecipeQueryService {

    /** The best-ranked recipe for a meal type that passes the default 40% threshold (briefing). */
    Optional<RecipeCard> topRecipeFor(UUID householdId, MealType mealType, LocalDate today);

    /** Ranked recipes that use an ingredient, all scores included (R6: highlight recipes for expiring items). */
    List<RecipeCard> recipesUsing(UUID householdId, UUID ingredientId, LocalDate today);

    /** Recipe names copied onto meal plans, for showing where a shopping line came from (API.md §7.6). */
    Map<UUID, String> mealPlanNames(UUID householdId, Collection<UUID> mealPlanIds);
}
