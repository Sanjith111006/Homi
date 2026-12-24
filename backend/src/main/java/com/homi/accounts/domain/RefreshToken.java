package com.homi.accounts.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * A stored refresh token (DATABASE.md §4.1 {@code refresh_tokens}). Only the SHA-256 hash of the
 * opaque value is stored. Tokens rotated from one login share a {@code familyId}.
 */
@Entity
@Table(name = "refresh_tokens")
@EntityListeners(AuditingEntityListener.class)
public class RefreshToken {

    /** API.md §3.3 (ADR 0014): tabs that refresh at the same time get the same new token for 10 seconds. */
    public static final Duration REUSE_GRACE = Duration.ofSeconds(10);

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "family_id", nullable = false)
    private UUID familyId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "rotated_at")
    private Instant rotatedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RefreshToken() {
    }

    public RefreshToken(UUID userId, String tokenHash, UUID familyId, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.familyId = familyId;
        this.expiresAt = expiresAt;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getFamilyId() {
        return familyId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isUsable(Instant now) {
        return revokedAt == null && rotatedAt == null && now.isBefore(expiresAt);
    }

    /** A token that was already exchanged is being presented again (ARCHITECTURE.md §9.1 theft detection). */
    public boolean wasRotated() {
        return rotatedAt != null;
    }

    /** API6: rotated moments ago and not revoked, so this is another tab rather than a thief. */
    public boolean isWithinGrace(Instant now) {
        return rotatedAt != null && revokedAt == null && now.isBefore(rotatedAt.plus(REUSE_GRACE));
    }

    public void markRotated(Instant now) {
        this.rotatedAt = now;
    }
}
