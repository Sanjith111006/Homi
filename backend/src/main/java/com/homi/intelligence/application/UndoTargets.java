package com.homi.intelligence.application;

/**
 * How rules record changes that undo must reverse (DESIGN §7.13): the {@code target_table} that
 * selects a {@link ChangeReverter} and the keys of {@code previous_state}. Shared by the rules,
 * which write them, and the reverters, which read them.
 */
public final class UndoTargets {

    /** R1: an item added to the Shopping list, removed through {@code ShoppingService.delete}. */
    public static final String SHOPPING_ITEMS = "shopping_items";

    /** R3: the cooking task of a meal plan, removed through {@code TaskCommandService.deleteByMealPlan}. */
    public static final String MEAL_PLAN_TASKS = "tasks";
    public static final String MEAL_PLAN_ID = "mealPlanId";

    /** R5 and R9: stock taken from or added to a pantry item. */
    public static final String PANTRY_ITEMS = "pantry_items";
    public static final String INGREDIENT_ID = "ingredientId";
    /** R5: the amount deducted, in {@link #UNIT}, given back by undo. */
    public static final String DEDUCTED = "deducted";
    /** R9: the amount added, in {@link #ADDED_UNIT}, taken out again by undo. */
    public static final String ADDED = "added";
    public static final String UNIT = "unit";
    public static final String ADDED_UNIT = "addedUnit";

    private UndoTargets() {
    }
}
