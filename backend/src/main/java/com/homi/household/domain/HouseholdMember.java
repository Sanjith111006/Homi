package com.homi.household.domain;

import com.homi.common.security.HouseholdRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** DATABASE.md §4.2 {@code household_members}. The user ID is the key: one household per user (A2). */
@Entity
@Table(name = "household_members")
public class HouseholdMember {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HouseholdRole role;

    @Column(name = "colour_index", nullable = false)
    private short colourIndex;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    protected HouseholdMember() {
    }

    public HouseholdMember(UUID userId, UUID householdId, HouseholdRole role, int colourIndex, Instant joinedAt) {
        this.userId = Objects.requireNonNull(userId);
        this.householdId = Objects.requireNonNull(householdId);
        this.role = Objects.requireNonNull(role);
        this.colourIndex = (short) colourIndex;
        this.joinedAt = Objects.requireNonNull(joinedAt);
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public HouseholdRole getRole() {
        return role;
    }

    public boolean isOwner() {
        return role == HouseholdRole.OWNER;
    }

    public int getColourIndex() {
        return colourIndex;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public void changeRole(HouseholdRole newRole) {
        this.role = Objects.requireNonNull(newRole);
    }
}
