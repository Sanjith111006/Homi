package com.homi.household.application;

import com.homi.household.domain.Cuisine;
import com.homi.household.domain.Diet;
import java.util.List;
import java.util.Optional;

/**
 * Partial update of household settings (FR-HH-07). A {@code null} field is unchanged; for
 * {@code dietaryPreference}, {@code Optional.empty()} clears it (API.md §2.3 PATCH semantics).
 */
public record UpdateHouseholdCommand(String name, String timezone, Optional<Diet> dietaryPreference,
                                     List<Cuisine> preferredCuisines, int version) {
}
