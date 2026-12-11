package com.homi.homecare.domain;

import com.homi.common.time.Recurrence;
import com.homi.common.time.RecurrenceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** DATABASE.md §4.4 {@code chores}: a shared, always-recurring household chore (FR-CHORE-01). */
@Entity
@Table(name = "chores")
@EntityListeners(AuditingEntityListener.class)
public class Chore {

    @Id
    private UUID id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChoreCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "recurrence_type", nullable = false)
    private RecurrenceType recurrenceType;

    @Column(name = "recurrence_weekdays")
    private Short recurrenceWeekdays;

    @Column(name = "recurrence_month_day")
    private Short recurrenceMonthDay;

    @Column(name = "recurrence_interval_days")
    private Short recurrenceIntervalDays;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "due_time")
    private LocalTime dueTime;

    @Column(name = "assignee_user_id")
    private UUID assigneeUserId;

    @Column(name = "created_by_user_id")
    private UUID createdByUserId;

    @Column(nullable = false)
    private boolean active;

    @Version
    @Column(nullable = false)
    private int version;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Chore() {
    }

    public Chore(UUID householdId, UUID createdByUserId, String title) {
        this.id = UUID.randomUUID();
        this.householdId = Objects.requireNonNull(householdId);
        this.createdByUserId = createdByUserId;
        this.title = Objects.requireNonNull(title);
        this.category = ChoreCategory.OTHER;
        this.active = true;
    }

    public void rename(String newTitle) {
        this.title = Objects.requireNonNull(newTitle);
    }

    public void changeCategory(ChoreCategory newCategory) {
        this.category = Objects.requireNonNull(newCategory);
    }

    public void changeRecurrence(Recurrence recurrence) {
        if (!recurrence.isRecurring()) {
            throw new IllegalArgumentException("Chores always repeat");
        }
        this.recurrenceType = recurrence.type();
        this.recurrenceWeekdays = recurrence.weekdayMask();
        this.recurrenceMonthDay = recurrence.monthDay() == null ? null : recurrence.monthDay().shortValue();
        this.recurrenceIntervalDays = recurrence.intervalDays() == null ? null : recurrence.intervalDays().shortValue();
    }

    public void changeStartDate(LocalDate date) {
        this.startDate = Objects.requireNonNull(date);
    }

    public void changeDueTime(LocalTime time) {
        this.dueTime = time;
    }

    public void assignTo(UUID userId) {
        this.assigneeUserId = userId;
    }

    public void setActive(boolean isActive) {
        this.active = isActive;
    }

    public UUID getId() {
        return id;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public String getTitle() {
        return title;
    }

    public ChoreCategory getCategory() {
        return category;
    }

    public Recurrence getRecurrence() {
        return new Recurrence(recurrenceType, Recurrence.weekdaysFromMask(recurrenceWeekdays),
                recurrenceMonthDay == null ? null : recurrenceMonthDay.intValue(),
                recurrenceIntervalDays == null ? null : recurrenceIntervalDays.intValue());
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalTime getDueTime() {
        return dueTime;
    }

    public Optional<UUID> getAssigneeUserId() {
        return Optional.ofNullable(assigneeUserId);
    }

    public Optional<UUID> getCreatedByUserId() {
        return Optional.ofNullable(createdByUserId);
    }

    public boolean isActive() {
        return active;
    }

    public int getVersion() {
        return version;
    }
}
