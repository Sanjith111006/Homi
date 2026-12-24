package com.homi.pantry.domain;

import com.homi.pantry.application.PantryChangeReason;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.homi.common.persistence.AssignedIdEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;

/** One recorded quantity change (FR-PAN-08). Append-only. */
@Entity
@Table(name = "pantry_log")
public class PantryLogEntry extends AssignedIdEntity {

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(name = "pantry_item_id", nullable = false, updatable = false)
    private UUID pantryItemId;

    @Column(name = "change_amount", nullable = false, updatable = false, precision = 12, scale = 3)
    private BigDecimal changeAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, updatable = false)
    private PantryChangeReason reason;

    @Column(name = "user_id", updatable = false)
    private UUID userId;

    @Column(name = "action_batch_id", updatable = false)
    private UUID actionBatchId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PantryLogEntry() {
    }

    public PantryLogEntry(PantryItem item, BigDecimal changeAmount, PantryChangeReason reason, UUID userId,
            UUID actionBatchId) {
        super(UUID.randomUUID());
        if (Objects.requireNonNull(changeAmount).signum() == 0) {
            throw new IllegalArgumentException("A logged change must not be zero");
        }
        this.householdId = item.getHouseholdId();
        this.pantryItemId = item.getId();
        this.changeAmount = changeAmount;
        this.reason = Objects.requireNonNull(reason);
        this.userId = userId;
        this.actionBatchId = actionBatchId;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getPantryItemId() {
        return pantryItemId;
    }

    public BigDecimal getChangeAmount() {
        return changeAmount;
    }

    public PantryChangeReason getReason() {
        return reason;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getActionBatchId() {
        return actionBatchId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
