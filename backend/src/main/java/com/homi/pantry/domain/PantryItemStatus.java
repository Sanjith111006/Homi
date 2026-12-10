package com.homi.pantry.domain;

/** Item-level statuses (FR-PAN-05, API.md §7.5 {@code PantryItem.status}). An item can have several. */
public enum PantryItemStatus {
    EXPIRING_SOON,
    EXPIRED,
    LOW_STOCK,
    OUT_OF_STOCK
}
