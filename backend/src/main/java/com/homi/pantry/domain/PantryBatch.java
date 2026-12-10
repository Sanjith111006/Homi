package com.homi.pantry.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

import com.homi.common.persistence.AssignedIdEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * A quantity of one pantry item with one expiry date (FR-PAN-04). At most one batch per item and
 * expiry date, including at most one without an expiry date.
 */
@Entity
@Table(name = "pantry_batches")
public class PantryBatch extends AssignedIdEntity {

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(name = "pantry_item_id", nullable = false, updatable = false)
    private UUID pantryItemId;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "expiry_date", updatable = false)
    private LocalDate expiryDate;

    @Column(name = "expiry_acknowledged_at")
    private Instant expiryAcknowledgedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PantryBatch() {
    }

    public PantryBatch(PantryItem item, BigDecimal quantity, LocalDate expiryDate) {
        super(UUID.randomUUID());
        this.householdId = item.getHouseholdId();
        this.pantryItemId = item.getId();
        this.quantity = requireNonNegative(quantity);
        this.expiryDate = expiryDate;
    }

    /** Merging stock into this batch (same item and expiry date, FR-PAN-04). */
    public void add(BigDecimal amount) {
        if (Objects.requireNonNull(amount).signum() <= 0) {
            throw new IllegalArgumentException("Added amount must be positive");
        }
        quantity = quantity.add(amount);
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = requireNonNegative(quantity);
    }

    /** The user chose Keep for an expired batch (FR-PAN-09). */
    public void acknowledgeExpiry(Instant now) {
        this.expiryAcknowledgedAt = Objects.requireNonNull(now);
    }

    public BatchSnapshot toSnapshot() {
        return new BatchSnapshot(getId(), quantity, expiryDate, expiryAcknowledgedAt != null);
    }

    private static BigDecimal requireNonNegative(BigDecimal value) {
        if (Objects.requireNonNull(value).signum() < 0) {
            throw new IllegalArgumentException("Batch quantity must not be negative");
        }
        return value;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getPantryItemId() {
        return pantryItemId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public Instant getExpiryAcknowledgedAt() {
        return expiryAcknowledgedAt;
    }
}
