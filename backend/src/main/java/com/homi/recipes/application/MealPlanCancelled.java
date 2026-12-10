package com.homi.recipes.application;

import java.util.UUID;

/** Published in the transaction when a planned meal is cancelled (API.md §9.2); the tasks module removes the cooking task. */
public record MealPlanCancelled(UUID householdId, UUID mealPlanId, UUID actionBatchId) {
}
