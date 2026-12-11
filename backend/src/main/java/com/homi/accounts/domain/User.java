package com.homi.accounts.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** A HOMI account (DATABASE.md §4.1 {@code users}). Never leaves the accounts module. */
@Entity
@Table(name = "users")
@EntityListeners(AuditingEntityListener.class)
public class User {

    /** FR-INT-04 default briefing time; matches the column default. */
    public static final LocalTime DEFAULT_BRIEFING_TIME = LocalTime.of(7, 30);

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "briefing_time", nullable = false)
    private LocalTime briefingTime;

    /** Notification types the user turned off (US-74); every other type is on. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "disabled_notification_types", nullable = false, columnDefinition = "text[]")
    private List<String> disabledNotificationTypes = new ArrayList<>();

    @Column(name = "failed_login_count", nullable = false)
    private short failedLoginCount;

    @Column(name = "failed_login_window_start")
    private Instant failedLoginWindowStart;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "password_changed_at", nullable = false)
    private Instant passwordChangedAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
    }

    public User(String name, String email, String passwordHash, Instant now) {
        this.id = UUID.randomUUID();
        this.name = Objects.requireNonNull(name);
        this.email = EmailAddresses.normalise(email);
        this.passwordHash = Objects.requireNonNull(passwordHash);
        this.briefingTime = DEFAULT_BRIEFING_TIME;
        this.passwordChangedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public LocalTime getBriefingTime() {
        return briefingTime;
    }

    public void rename(String newName) {
        this.name = Objects.requireNonNull(newName);
    }

    public void changeBriefingTime(LocalTime time) {
        this.briefingTime = Objects.requireNonNull(time);
    }

    public void changePassword(String newHash, Instant now) {
        this.passwordHash = Objects.requireNonNull(newHash);
        this.passwordChangedAt = now;
    }

    public Set<String> getDisabledNotificationTypes() {
        return Set.copyOf(disabledNotificationTypes);
    }

    public void replaceDisabledNotificationTypes(Collection<String> types) {
        this.disabledNotificationTypes = new ArrayList<>(new TreeSet<>(types));
    }

    public LoginLockout.State lockoutState() {
        return new LoginLockout.State(failedLoginCount, failedLoginWindowStart, lockedUntil);
    }

    public void applyLockoutState(LoginLockout.State state) {
        this.failedLoginCount = (short) state.failedCount();
        this.failedLoginWindowStart = state.windowStart();
        this.lockedUntil = state.lockedUntil();
    }

    public Optional<Instant> lockedUntil() {
        return Optional.ofNullable(lockedUntil);
    }
}
