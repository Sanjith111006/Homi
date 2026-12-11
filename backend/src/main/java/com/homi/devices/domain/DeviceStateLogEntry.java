package com.homi.devices.domain;

import com.homi.common.persistence.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** DATABASE.md §4.9 {@code device_state_log}: one on/off change, by a user or a schedule. */
@Entity
@Table(name = "device_state_log")
public class DeviceStateLogEntry extends AssignedIdEntity {

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Column(name = "device_id", nullable = false, updatable = false)
    private UUID deviceId;

    @Column(name = "is_on", nullable = false, updatable = false)
    private boolean poweredOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private DeviceStateSource source;

    @Column(name = "user_id", updatable = false)
    private UUID userId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DeviceStateLogEntry() {
    }

    public DeviceStateLogEntry(Device device, DeviceStateSource source, UUID userId, Instant createdAt) {
        super(UUID.randomUUID());
        this.householdId = device.getHouseholdId();
        this.deviceId = device.getId();
        this.poweredOn = device.isOn();
        this.source = Objects.requireNonNull(source);
        this.userId = userId;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public boolean isOn() {
        return poweredOn;
    }

    public DeviceStateSource getSource() {
        return source;
    }

    public Optional<UUID> getUserId() {
        return Optional.ofNullable(userId);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
