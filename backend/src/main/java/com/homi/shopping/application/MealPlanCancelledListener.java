package com.homi.shopping.application;

import com.homi.recipes.application.MealPlanCancelled;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Removes a cancelled meal's unbought shopping contributions (API.md §8.7). It listens
 * synchronously, so the removal happens in the cancelling transaction and is undone with it.
 */
@Component
class MealPlanCancelledListener {

    private final ShoppingCommandService shopping;

    MealPlanCancelledListener(ShoppingCommandService shopping) {
        this.shopping = shopping;
    }

    @EventListener
    void on(MealPlanCancelled event) {
        shopping.removeMealPlanContributions(event.householdId(), event.mealPlanId());
    }
}
