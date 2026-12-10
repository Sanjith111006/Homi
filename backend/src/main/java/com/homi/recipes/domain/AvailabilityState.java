package com.homi.recipes.domain;

/** Per-ingredient availability shown on the recipe detail (FR-COOK-07, API.md §7.6). */
public enum AvailabilityState {
    AVAILABLE,
    NOT_ENOUGH,
    MISSING,
    CHECK_QUANTITY,
    STAPLE;

    /** States that count towards the match score (FR-COOK-03). */
    public boolean countsAsAvailable() {
        return this == AVAILABLE || this == STAPLE || this == CHECK_QUANTITY;
    }
}
