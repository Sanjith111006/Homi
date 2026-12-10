package com.homi.recipes.domain;

import java.util.UUID;

/** The matcher's verdict for one recipe ingredient. */
public record IngredientAvailability(UUID ingredientId, String name, AvailabilityState state, boolean isEssential) {
}
