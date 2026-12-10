package com.homi.pantry.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * The state of one pantry batch needed by the pure pantry rules.
 *
 * @param expiryDate         null when the batch does not expire
 * @param expiryAcknowledged true once the user chose "Keep" for an expired batch (FR-PAN-09)
 */
public record BatchSnapshot(UUID id, BigDecimal quantity, LocalDate expiryDate, boolean expiryAcknowledged) {

    public BatchSnapshot {
        Objects.requireNonNull(id);
        Objects.requireNonNull(quantity);
        if (quantity.signum() < 0) {
            throw new IllegalArgumentException("Batch quantity cannot be negative");
        }
    }

    public boolean hasExpiry() {
        return expiryDate != null;
    }
}
