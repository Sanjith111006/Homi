package com.homi.notifications.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * DATABASE.md §4.11 {@code push_subscriptions}: one browser's FCM token. The token is a secret-like
 * value: never logged or returned (AGENTS.md §7.3).
 */
@Entity
@Table(name = "push_subscriptions")
public class PushSubscription {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "fcm_token", nullable = false, updatable = false)
    private String fcmToken;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PushSubscription() {
    }

    public PushSubscription(UUID userId, String fcmToken, String userAgent, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = Objects.requireNonNull(userId);
        this.fcmToken = Objects.requireNonNull(fcmToken);
        this.userAgent = userAgent;
        this.lastUsedAt = now;
        this.createdAt = now;
    }

    /** API.md §8.12: a token registered by another user on a shared browser moves to the new user. */
    public void moveTo(UUID newUserId, String newUserAgent, Instant now) {
        this.userId = Objects.requireNonNull(newUserId);
        this.userAgent = newUserAgent;
        this.lastUsedAt = now;
    }

    public void markUsed(Instant now) {
        this.lastUsedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getFcmToken() {
        return fcmToken;
    }
}
