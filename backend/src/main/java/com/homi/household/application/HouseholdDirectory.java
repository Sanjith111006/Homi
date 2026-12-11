package com.homi.household.application;

import com.homi.common.security.HouseholdRole;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Public interface of the household module for all other modules (API.md §9.1). Every operation
 * takes the household ID explicitly and returns read models, never entities.
 */
public interface HouseholdDirectory {

    Optional<HouseholdInfo> findHousehold(UUID householdId);

    /** Current members ordered by join date. */
    List<MemberInfo> listMembers(UUID householdId);

    boolean isMember(UUID householdId, UUID userId);

    /** Ingredient IDs of the household's pantry staples, always treated as available (FR-COOK-04). */
    Set<UUID> stapleIngredientIds(UUID householdId);

    /** IANA timezone of every household, for jobs that act at household-local times (FR-NOT-07). */
    Map<UUID, String> listTimezones();

    /** Household settings other modules need (timezone for scheduling, diet for recipes, rules for the engine). */
    record HouseholdInfo(UUID id, String name, String timezone, String dietaryPreference,
                         List<String> preferredCuisines, List<String> disabledRules) {
    }

    record MemberInfo(UUID userId, String name, HouseholdRole role, int colourIndex) {
    }
}
