package com.homi.household.application;

import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.household.persistence.PantryStapleStore;
import com.homi.household.application.IngredientCatalog.Ingredient;
import java.time.Clock;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pantry staples: ingredients a household always has, treated as available by recipe matching
 * (FR-COOK-04, FR-HH-07, API.md §8.3). Any member reads them; only the Owner replaces them.
 */
@Service
public class PantryStapleService {

    /** API.md §8.3: at most 50 staples. */
    public static final int MAX_STAPLES = 50;

    /** FR-COOK-04 defaults: salt, water, sugar, cooking oil, turmeric, red chilli powder (seed keys). */
    static final Set<String> DEFAULT_SEED_KEYS =
            Set.of("salt", "water", "sugar", "cooking_oil", "turmeric", "red_chilli_powder");

    private final PantryStapleStore staples;
    private final IngredientCatalog catalog;
    private final Clock clock;

    PantryStapleService(PantryStapleStore staples, IngredientCatalog catalog, Clock clock) {
        this.staples = staples;
        this.catalog = catalog;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Ingredient> list(HouseholdContext context) {
        UUID householdId = context.requireHouseholdId();
        return sorted(catalog.findVisible(householdId, staples.findIngredientIds(householdId)));
    }

    /**
     * Replaces the staples (Owner only). IDs must be unique and visible to the household (system
     * ingredients or its own custom ones), otherwise {@code 400}.
     */
    @Transactional
    public List<Ingredient> replace(HouseholdContext context, List<UUID> ingredientIds) {
        UUID householdId = context.requireOwnerHouseholdId();
        Set<UUID> unique = new HashSet<>(ingredientIds);
        if (ingredientIds.size() > MAX_STAPLES || unique.size() != ingredientIds.size() || unique.contains(null)) {
            throw ValidationException.ofField("ingredientIds", "INVALID_VALUE",
                    "Choose up to 50 different ingredients.");
        }
        Map<UUID, Ingredient> visible = catalog.findVisible(householdId, unique);
        if (!visible.keySet().containsAll(unique)) {
            throw ValidationException.ofField("ingredientIds", "INVALID_VALUE", "Some ingredients don't exist.");
        }
        staples.replace(householdId, ingredientIds, clock.instant());
        return sorted(visible);
    }

    /** Gives a new household its default staples, in the transaction that creates it (API.md §8.3). */
    void addDefaults(UUID householdId) {
        staples.replace(householdId, catalog.findSystemIngredientIds(DEFAULT_SEED_KEYS), clock.instant());
    }

    private static List<Ingredient> sorted(Map<UUID, Ingredient> refs) {
        return refs.values().stream()
                .sorted(Comparator.comparing(Ingredient::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }
}
