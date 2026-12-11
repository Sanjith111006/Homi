package com.homi.pantry.domain;

import com.homi.pantry.application.Unit;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

import com.homi.common.persistence.AssignedIdEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** One ingredient in one household's pantry (FR-PAN-01). Quantities live in its batches. */
@Entity
@Table(name = "pantry_items")
public class PantryItem extends AssignedIdEntity {

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(name = "ingredient_id", nullable = false, updatable = false)
    private UUID ingredientId;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit", nullable = false)
    private Unit unit;

    @Column(name = "low_stock_threshold", nullable = false, precision = 12, scale = 3)
    private BigDecimal lowStockThreshold;

    @Enumerated(EnumType.STRING)
    @Column(name = "storage_location")
    private StorageLocation storageLocation;

    @Column(name = "out_of_stock_since")
    private LocalDate outOfStockSince;

    @Column(name = "updated_by_user_id")
    private UUID updatedByUserId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PantryItem() {
    }

    public PantryItem(UUID householdId, UUID ingredientId, Unit unit, BigDecimal lowStockThreshold,
            StorageLocation storageLocation, UUID createdByUserId) {
        super(UUID.randomUUID());
        this.householdId = Objects.requireNonNull(householdId);
        this.ingredientId = Objects.requireNonNull(ingredientId);
        this.unit = Objects.requireNonNull(unit);
        this.lowStockThreshold = requireNonNegative(lowStockThreshold);
        this.storageLocation = storageLocation;
        this.updatedByUserId = createdByUserId;
    }

    public void changeSettings(BigDecimal lowStockThreshold, StorageLocation storageLocation, UUID userId) {
        this.lowStockThreshold = requireNonNegative(lowStockThreshold);
        this.storageLocation = storageLocation;
        this.updatedByUserId = userId;
    }

    /**
     * Records the new total after a quantity change: the out-of-stock date starts when the total
     * reaches zero and clears when stock returns (FR-PAN-06).
     */
    public void recordTotal(BigDecimal total, LocalDate today, UUID userId) {
        if (total.signum() == 0) {
            if (outOfStockSince == null) {
                outOfStockSince = Objects.requireNonNull(today);
            }
        } else {
            outOfStockSince = null;
        }
        this.updatedByUserId = userId;
    }

    private static BigDecimal requireNonNegative(BigDecimal value) {
        if (Objects.requireNonNull(value).signum() < 0) {
            throw new IllegalArgumentException("Low-stock threshold must not be negative");
        }
        return value;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getIngredientId() {
        return ingredientId;
    }

    public Unit getUnit() {
        return unit;
    }

    public BigDecimal getLowStockThreshold() {
        return lowStockThreshold;
    }

    public StorageLocation getStorageLocation() {
        return storageLocation;
    }

    public LocalDate getOutOfStockSince() {
        return outOfStockSince;
    }

    public UUID getUpdatedByUserId() {
        return updatedByUserId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
