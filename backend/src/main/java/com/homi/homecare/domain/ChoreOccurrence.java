package com.homi.homecare.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * DATABASE.md §4.4 {@code chore_occurrences}: one due date of a chore. The assignee is a snapshot
 * taken when generated, so history shows who was responsible even after reassignment.
 */
@Entity
@Table(name = "chore_occurrences")
@EntityListeners(AuditingEntityListener.class)
public class ChoreOccurrence {

    @Id
    private UUID id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(name = "chore_id", nullable = false)
    private UUID choreId;

    @Column(name = "scheduled_date", nullable = false, updatable = false)
    private LocalDate scheduledDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "due_time")
    private LocalTime dueTime;

    @Column(name = "assignee_user_id")
    private UUID assigneeUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OccurrenceStatus status;

    @Column(name = "completed_by_user_id")
    private UUID completedByUserId;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "remind_at")
    private Instant remindAt;

    @Column(name = "reminder_sent_at")
    private Instant reminderSentAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ChoreOccurrence() {
    }

    public static ChoreOccurrence generate(Chore chore, LocalDate date, ZoneId zone) {
        ChoreOccurrence occurrence = new ChoreOccurrence();
        occurrence.id = UUID.randomUUID();
        occurrence.householdId = chore.getHouseholdId();
        occurrence.choreId = chore.getId();
        occurrence.scheduledDate = Objects.requireNonNull(date);
        occurrence.assigneeUserId = chore.getAssigneeUserId().orElse(null);
        occurrence.status = OccurrenceStatus.PENDING;
        occurrence.moveTo(date, chore.getDueTime(), zone);
        return occurrence;
    }

    /** Moves the due date (R11, J5); the scheduled date never changes. Recomputes the reminder. */
    public void moveTo(LocalDate date, LocalTime time, ZoneId zone) {
        this.dueDate = Objects.requireNonNull(date);
        this.dueTime = time;
        recomputeReminder(zone);
    }

    public void recomputeReminder(ZoneId zone) {
        Instant newRemindAt = ChoreSchedule.remindAt(dueDate, dueTime, zone);
        if (!Objects.equals(newRemindAt, remindAt)) {
            this.remindAt = newRemindAt;
            this.reminderSentAt = null;
        }
    }

    /** The "Chore due" reminder was handled (FR-NOT-05). */
    public void markReminderSent(Instant now) {
        this.reminderSentAt = now;
    }

    /** FR-CHORE-05: records who completed it and when. */
    public void complete(UUID userId, Instant now) {
        if (status != OccurrenceStatus.DONE) {
            this.status = OccurrenceStatus.DONE;
            this.completedByUserId = userId;
            this.completedAt = now;
        }
    }

    /** Back to open: {@code PENDING}, or {@code MISSED} once the due date has passed. */
    public void reopen(LocalDate today) {
        this.status = ChoreSchedule.openStatus(dueDate, today);
        this.completedByUserId = null;
        this.completedAt = null;
    }

    public void markMissed() {
        this.status = OccurrenceStatus.MISSED;
    }

    public void markPending() {
        this.status = OccurrenceStatus.PENDING;
    }

    public UUID getId() {
        return id;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getChoreId() {
        return choreId;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalTime getDueTime() {
        return dueTime;
    }

    public Optional<UUID> getAssigneeUserId() {
        return Optional.ofNullable(assigneeUserId);
    }

    public OccurrenceStatus getStatus() {
        return status;
    }

    public Optional<UUID> getCompletedByUserId() {
        return Optional.ofNullable(completedByUserId);
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
