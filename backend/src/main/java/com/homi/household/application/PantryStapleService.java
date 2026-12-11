package com.homi.household.application;

import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.household.persistence.PantryStapleStore;
import com.homi.pantry.application.PantryQueryService;
import com.homi.pantry.application.PantryQueryService.IngredientRef;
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

    private final PantryStapleStore staples;
    private final PantryQueryService pantry;
    private final Clock clock;

    PantryStapleService(PantryStapleStore staples, PantryQueryService pantry, Clock clock) {
        this.staples = staples;
        this.pantry = pantry;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<IngredientRef> list(HouseholdContext context) {
        UUID householdId = context.requireHouseholdId();
        return sorted(pantry.ingredients(householdId, staples.findIngredientIds(householdId)));
    }

    /**
     * Replaces the staples (Owner only). IDs must be unique and visible to the household (system
     * ingredients or its own custom ones), otherwise {@code 400}.
     */
    @Transactional
    public List<IngredientRef> replace(HouseholdContext context, List<UUID> ingredientIds) {
        UUID householdId = context.requireOwnerHouseholdId();
        Set<UUID> unique = new HashSet<>(ingredientIds);
        if (ingredientIds.size() > MAX_STAPLES || unique.size() != ingredientIds.size() || unique.contains(null)) {
            throw ValidationException.ofField("ingredientIds", "INVALID_VALUE",
                    "Choose up to 50 different ingredients.");
        }
        Map<UUID, IngredientRef> visible = pantry.ingredients(householdId, unique);
        if (!visible.keySet().containsAll(unique)) {
            throw ValidationException.ofField("ingredientIds", "INVALID_VALUE", "Some ingredients don't exist.");
        }
        staples.replace(householdId, ingredientIds, clock.instant());
        return sorted(visible);
    }

    private static List<IngredientRef> sorted(Map<UUID, IngredientRef> refs) {
        return refs.values().stream()
                .sorted(Comparator.comparing(IngredientRef::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }
}
