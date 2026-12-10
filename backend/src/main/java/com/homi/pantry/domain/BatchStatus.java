package com.homi.pantry.domain;

/** Expiry status of a single batch (API.md §7.5 {@code PantryBatch.status}). */
public enum BatchStatus {
    OK,
    EXPIRING_SOON,
    EXPIRED,
    EXPIRED_KEPT
}
