package com.homi.devices.domain;

import com.homi.common.persistence.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * DATABASE.md §4.9 {@code devices}: a simulated smart-home device (PRD D1, ADR 0010). No real
 * hardware is ever contacted; turning it on or off only changes this row and the log.
 */
@Entity
@Table(name = "devices")
@EntityListeners(AuditingEntityListener.class)
public class Device extends AssignedIdEntity {

    public static final int MAX_NAME_LENGTH = 40;

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private DeviceType type;

    @Column(nullable = false)
    private String room;

    @Column(name = "is_on", nullable = false)
    private boolean poweredOn;

    @Column(name = "last_changed_at")
    private Instant lastChangedAt;

    @Column(name = "last_changed_by_user_id")
    private UUID lastChangedByUserId;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Device() {
    }

    public Device(UUID householdId, String name, DeviceType type, String room) {
        super(UUID.randomUUID());
        this.householdId = Objects.requireNonNull(householdId);
        this.type = Objects.requireNonNull(type);
        rename(name);
        moveTo(room);
    }

    public void rename(String newName) {
        this.name = Objects.requireNonNull(newName);
    }

    public void moveTo(String newRoom) {
        this.room = Objects.requireNonNull(newRoom);
    }

    /**
     * Sets the state. Returns false when it already was in that state, so no log entry is needed.
     *
     * @param userId null when a schedule changed it
     */
    public boolean switchTo(boolean turnOn, UUID userId, Instant at) {
        if (poweredOn == turnOn) {
            return false;
        }
        this.poweredOn = turnOn;
        this.lastChangedAt = at;
        this.lastChangedByUserId = userId;
        return true;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public String getName() {
        return name;
    }

    public DeviceType getType() {
        return type;
    }

    public String getRoom() {
        return room;
    }

    public boolean isOn() {
        return poweredOn;
    }

    public Optional<Instant> getLastChangedAt() {
        return Optional.ofNullable(lastChangedAt);
    }

    public Optional<UUID> getLastChangedByUserId() {
        return Optional.ofNullable(lastChangedByUserId);
    }
}
