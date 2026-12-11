package com.homi.devices.domain;

import com.homi.common.persistence.AssignedIdEntity;
import com.homi.common.time.Recurrence;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * DATABASE.md §4.9 {@code device_schedules} (US-82): turn a device on or off at a household-local
 * time on chosen weekdays. {@code next_run_at} is kept up to date for the schedule runner.
 */
@Entity
@Table(name = "device_schedules")
@EntityListeners(AuditingEntityListener.class)
public class DeviceSchedule extends AssignedIdEntity {

    /** API.md §8.10: at most 10 schedules per device. */
    public static final int MAX_PER_DEVICE = 10;

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(name = "device_id", nullable = false, updatable = false)
    private UUID deviceId;

    @Column(name = "turn_on", nullable = false)
    private boolean turnOn;

    @Column(name = "time_of_day", nullable = false)
    private LocalTime timeOfDay;

    /** Monday = 1 … Sunday = 64, as {@link Recurrence#weekdayMask()}. */
    @Column(nullable = false)
    private short weekdays;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "next_run_at")
    private Instant nextRunAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DeviceSchedule() {
    }

    public DeviceSchedule(UUID householdId, UUID deviceId, boolean turnOn, LocalTime timeOfDay, Set<DayOfWeek> days,
                          boolean active, ZoneId zone, Instant now) {
        super(UUID.randomUUID());
        this.householdId = Objects.requireNonNull(householdId);
        this.deviceId = Objects.requireNonNull(deviceId);
        change(turnOn, timeOfDay, days, active, zone, now);
    }

    /** Replaces the settings and recomputes the next run. */
    public void change(boolean newTurnOn, LocalTime newTimeOfDay, Set<DayOfWeek> days, boolean newActive, ZoneId zone,
                       Instant now) {
        if (days == null || days.isEmpty()) {
            throw new IllegalArgumentException("At least one weekday is required");
        }
        this.turnOn = newTurnOn;
        this.timeOfDay = newTimeOfDay.withSecond(0).withNano(0);
        int mask = 0;
        for (DayOfWeek day : days) {
            mask |= 1 << (day.getValue() - 1);
        }
        this.weekdays = (short) mask;
        this.active = newActive;
        recompute(zone, now);
    }

    /** Next run strictly after {@code now}, or none while inactive. Also used after a timezone change. */
    public void recompute(ZoneId zone, Instant now) {
        this.nextRunAt = active ? ScheduleTimes.nextRun(timeOfDay, getWeekdays(), zone, now) : null;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public boolean isTurnOn() {
        return turnOn;
    }

    public LocalTime getTimeOfDay() {
        return timeOfDay;
    }

    public Set<DayOfWeek> getWeekdays() {
        return Recurrence.weekdaysFromMask(weekdays);
    }

    public boolean isActive() {
        return active;
    }

    public Optional<Instant> getNextRunAt() {
        return Optional.ofNullable(nextRunAt);
    }
}
