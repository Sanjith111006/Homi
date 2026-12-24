package com.homi.recipes.application;

import java.time.LocalTime;

/** Meal types (DATABASE.md §2.5) and their default cooking times for "Cook this" (FR-COOK-08). */
public enum MealType {
    BREAKFAST(LocalTime.of(8, 0)),
    LUNCH(LocalTime.of(13, 0)),
    SNACK(LocalTime.of(17, 0)),
    DINNER(LocalTime.of(20, 0));

    private final LocalTime defaultTime;

    MealType(LocalTime defaultTime) {
        this.defaultTime = defaultTime;
    }

    public LocalTime defaultTime() {
        return defaultTime;
    }
}
