package com.homi.tasks.domain;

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
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * DATABASE.md §4.3 {@code tasks}: a top-level task, or a step when {@code parentTaskId} is set.
 * Each occurrence of a recurring task is its own row, linked by {@code seriesId}.
 */
@Entity
@Table(name = "tasks")
@EntityListeners(AuditingEntityListener.class)
public class Task {

    @Id
    private UUID id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "parent_task_id")
    private UUID parentTaskId;

    @Column(name = "step_order")
    private Short stepOrder;

    @Column(nullable = false)
    private String title;

    private String notes;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "due_time")
    private LocalTime dueTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "reminder_offset_minutes")
    private Short reminderOffsetMinutes;

    @Column(name = "remind_at")
    private Instant remindAt;

    @Column(name = "reminder_sent_at")
    private Instant reminderSentAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "recurrence_type", nullable = false)
    private RecurrenceType recurrenceType;

    @Column(name = "recurrence_weekdays")
    private Short recurrenceWeekdays;

    @Column(name = "recurrence_month_day")
    private Short recurrenceMonthDay;

    @Column(name = "recurrence_interval_days")
    private Short recurrenceIntervalDays;

    @Column(name = "series_id")
    private UUID seriesId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskSource source;

    @Column(name = "source_key")
    private String sourceKey;

    @Column(name = "meal_plan_id")
    private UUID mealPlanId;

    @Version
    @Column(nullable = false)
    private int version;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Task() {
    }

    private Task(UUID id, UUID householdId, UUID userId, String title, TaskSource source) {
        this.id = id;
        this.householdId = Objects.requireNonNull(householdId);
        this.userId = Objects.requireNonNull(userId);
        this.title = Objects.requireNonNull(title);
        this.source = Objects.requireNonNull(source);
        this.priority = Priority.MEDIUM;
        this.status = TaskStatus.PENDING;
        this.recurrenceType = RecurrenceType.NONE;
    }

    public static Task topLevel(UUID householdId, UUID userId, String title, TaskSource source) {
        return new Task(UUID.randomUUID(), householdId, userId, title, source);
    }

    /** A step of {@code parent} at 1-based {@code order}; an existing step keeps its {@code id}. */
    public static Task step(Task parent, UUID id, int order, String title) {
        Task step = new Task(id == null ? UUID.randomUUID() : id, parent.householdId, parent.userId, title,
                parent.source);
        step.parentTaskId = parent.id;
        step.stepOrder = (short) order;
        return step;
    }

    /** The next occurrence of this recurring task on {@code date}, with the same fields (FR-TASK-04). */
    public Task nextOccurrence(LocalDate date, ZoneId zone) {
        Task next = new Task(UUID.randomUUID(), householdId, userId, title, source);
        next.notes = notes;
        next.priority = priority;
        next.recurrenceType = recurrenceType;
        next.recurrenceWeekdays = recurrenceWeekdays;
        next.recurrenceMonthDay = recurrenceMonthDay;
        next.recurrenceIntervalDays = recurrenceIntervalDays;
        next.seriesId = seriesId;
        next.schedule(date, dueTime, reminderOffsetMinutes == null ? null : reminderOffsetMinutes.intValue(), zone);
        return next;
    }

    public void rename(String newTitle) {
        this.title = Objects.requireNonNull(newTitle);
    }

    public void changeNotes(String newNotes) {
        this.notes = newNotes;
    }

    public void changePriority(Priority newPriority) {
        this.priority = Objects.requireNonNull(newPriority);
    }

    /**
     * Sets due date, time and reminder offset and recomputes {@code remind_at}. A changed reminder
     * instant is sent again (J8: rescheduling recomputes the reminder).
     */
    public void schedule(LocalDate date, LocalTime time, Integer offsetMinutes, ZoneId zone) {
        this.dueDate = date;
        this.dueTime = time;
        this.reminderOffsetMinutes = offsetMinutes == null ? null : offsetMinutes.shortValue();
        recomputeReminder(zone);
    }

    /** Recomputes {@code remind_at}, e.g. after the household timezone changed (API.md §8.3). */
    public void recomputeReminder(ZoneId zone) {
        Instant newRemindAt = TaskSchedule.remindAt(dueDate, dueTime, getReminderOffsetMinutes(), zone).orElse(null);
        if (!Objects.equals(newRemindAt, remindAt)) {
            this.remindAt = newRemindAt;
            this.reminderSentAt = null;
        }
    }

    /** Sets the recurrence; a recurring task joins a series (new one if needed), a one-off leaves it. */
    public void changeRecurrence(Recurrence recurrence) {
        this.recurrenceType = recurrence.type();
        this.recurrenceWeekdays = recurrence.weekdayMask();
        this.recurrenceMonthDay = recurrence.monthDay() == null ? null : recurrence.monthDay().shortValue();
        this.recurrenceIntervalDays = recurrence.intervalDays() == null ? null : recurrence.intervalDays().shortValue();
        if (!recurrence.isRecurring()) {
            this.seriesId = null;
        } else if (seriesId == null) {
            this.seriesId = UUID.randomUUID();
        }
    }

    /** The reminder notification was created (FR-NOT-05). */
    public void markReminderSent(Instant now) {
        this.reminderSentAt = now;
    }

    public void moveToPosition(int order) {
        this.stepOrder = (short) order;
    }

    public void linkToRule(String key, UUID mealPlan) {
        this.sourceKey = key;
        this.mealPlanId = mealPlan;
    }

    public void complete(Instant now) {
        if (status != TaskStatus.DONE) {
            this.status = TaskStatus.DONE;
            this.completedAt = now;
        }
    }

    public void reopen() {
        this.status = TaskStatus.PENDING;
        this.completedAt = null;
    }

    public void skip() {
        this.status = TaskStatus.SKIPPED;
        this.completedAt = null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getUserId() {
        return userId;
    }

    public Optional<UUID> getParentTaskId() {
        return Optional.ofNullable(parentTaskId);
    }

    public boolean isStep() {
        return parentTaskId != null;
    }

    public int getStepOrder() {
        return stepOrder == null ? 0 : stepOrder;
    }

    public String getTitle() {
        return title;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalTime getDueTime() {
        return dueTime;
    }

    public Priority getPriority() {
        return priority;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public boolean isDone() {
        return status == TaskStatus.DONE;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Integer getReminderOffsetMinutes() {
        return reminderOffsetMinutes == null ? null : reminderOffsetMinutes.intValue();
    }

    public Instant getRemindAt() {
        return remindAt;
    }

    public Recurrence getRecurrence() {
        return new Recurrence(recurrenceType, Recurrence.weekdaysFromMask(recurrenceWeekdays),
                recurrenceMonthDay == null ? null : recurrenceMonthDay.intValue(),
                recurrenceIntervalDays == null ? null : recurrenceIntervalDays.intValue());
    }

    public Optional<UUID> getSeriesId() {
        return Optional.ofNullable(seriesId);
    }

    public TaskSource getSource() {
        return source;
    }

    public Optional<UUID> getMealPlanId() {
        return Optional.ofNullable(mealPlanId);
    }

    public int getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
