package com.homi.household.application;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Port through which {@code household} looks up the ingredients of its pantry staples
 * (FR-COOK-04). Implemented by the {@code pantry} module, which owns the catalogue, so that
 * {@code household} (used by every module, API.md §9.1) depends on no business module and no
 * dependency cycle can form (ARCHITECTURE.md §4.3).
 */
public interface IngredientCatalog {

    /** The requested ingredients the household can see (system or its own); others are left out. */
    Map<UUID, Ingredient> findVisible(UUID householdId, Collection<UUID> ingredientIds);

    /** IDs of the system ingredients with these seed keys, for the default staples; unknown keys are left out. */
    Set<UUID> findSystemIngredientIds(Collection<String> seedKeys);

    /**
     * API.md §7.1 {@code IngredientRef}. Enum values are passed as their names.
     *
     * @param category      {@code ingredient_category} name, e.g. {@code SPICES}
     * @param canonicalUnit {@code unit} name, e.g. {@code G}
     */
    record Ingredient(UUID id, String name, String category, String canonicalUnit, boolean isCustom) {
    }
}
