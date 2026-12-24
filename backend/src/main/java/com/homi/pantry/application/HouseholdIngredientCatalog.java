package com.homi.pantry.application;

import com.homi.household.application.IngredientCatalog;
import com.homi.pantry.persistence.IngredientRepository;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implements the {@code household} module's {@link IngredientCatalog} port over
 * {@link PantryQueryService}, for pantry staples. Added by Person 2 with Person 3's approval.
 */
@Component
class HouseholdIngredientCatalog implements IngredientCatalog {

    private final PantryQueryService pantry;
    private final IngredientRepository ingredients;

    HouseholdIngredientCatalog(PantryQueryService pantry, IngredientRepository ingredients) {
        this.pantry = pantry;
        this.ingredients = ingredients;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findSystemIngredientIds(Collection<String> seedKeys) {
        return Set.copyOf(ingredients.findSystemIds(seedKeys));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Ingredient> findVisible(UUID householdId, Collection<UUID> ingredientIds) {
        return pantry.ingredients(householdId, ingredientIds).values().stream()
                .collect(Collectors.toMap(PantryQueryService.IngredientRef::id,
                        ref -> new Ingredient(ref.id(), ref.name(), ref.category().name(),
                                ref.canonicalUnit().name(), ref.isCustom())));
    }
}
