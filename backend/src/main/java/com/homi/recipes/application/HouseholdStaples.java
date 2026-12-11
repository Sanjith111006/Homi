package com.homi.recipes.application;

import java.util.Set;
import java.util.UUID;

/**
 * The household's pantry staples, always treated as available (FR-COOK-04). Staples belong to
 * the {@code household} module; this narrow interface is what {@code recipes} needs from
 * {@code HouseholdDirectory} (API.md §9.1, Person 2). {@code DirectoryHouseholdStaples}
 * adapts it.
 */
public interface HouseholdStaples {

    Set<UUID> stapleIngredientIds(UUID householdId);
}
