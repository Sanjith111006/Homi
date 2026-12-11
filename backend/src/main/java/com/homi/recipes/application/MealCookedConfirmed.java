package com.homi.recipes.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.homi.pantry.application.Unit;

/**
 * Published in the transaction by cooked confirmation (API.md §9.2). Rule R5 deducts the
 * confirmed amounts from the pantry, earliest expiry first. An empty list means "Skip".
 */
public record MealCookedConfirmed(UUID householdId, UUID userId, UUID mealPlanId, List<Deduction> deductions,
        UUID actionBatchId) {

    public MealCookedConfirmed {
        deductions = List.copyOf(deductions);
    }

    public record Deduction(UUID ingredientId, BigDecimal quantity, Unit unit) {
    }
}
