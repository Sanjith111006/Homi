package com.homi.intelligence.domain;

import com.homi.common.persistence.AssignedIdEntity;
import com.homi.common.web.ActionBatchRecorder.Trigger;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * DATABASE.md §4.10 {@code action_batches}: one user action whose automatic changes can be undone
 * together until {@code undoExpiresAt} (ARCHITECTURE.md §4.4).
 */
@Entity
@Table(name = "action_batches")
public class ActionBatch extends AssignedIdEntity {

    /** AD7 (ADR 0008): linked changes can be undone for 30 minutes. */
    public static final Duration UNDO_WINDOW = Duration.ofMinutes(30);

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(name = "user_id")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger", nullable = false, updatable = false)
    private Trigger trigger;

    @Column(name = "undo_expires_at", nullable = false, updatable = false)
    private Instant undoExpiresAt;

    @Column(name = "undone_at")
    private Instant undoneAt;

    // Set from the injected clock rather than by auditing, so it is consistent with undo_expires_at
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ActionBatch() {
    }

    public ActionBatch(UUID id, UUID householdId, UUID userId, Trigger trigger, Instant createdAt) {
        super(id);
        this.householdId = Objects.requireNonNull(householdId);
        this.userId = userId;
        this.trigger = Objects.requireNonNull(trigger);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.undoExpiresAt = createdAt.plus(UNDO_WINDOW);
    }

    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(undoExpiresAt);
    }

    public boolean isUndone() {
        return undoneAt != null;
    }

    public void markUndone(Instant now) {
        if (undoneAt != null) {
            throw new IllegalStateException("A batch can be undone only once");
        }
        this.undoneAt = now;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public Optional<UUID> getUserId() {
        return Optional.ofNullable(userId);
    }

    public Trigger getTrigger() {
        return trigger;
    }

    public Instant getUndoExpiresAt() {
        return undoExpiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
