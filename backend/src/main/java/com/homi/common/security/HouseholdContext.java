package com.homi.common.security;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.ForbiddenException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * The authenticated user and their current membership, loaded from the database on every request
 * (ARCHITECTURE.md §9.4). This is the <b>only</b> source of the user and household ID used for
 * data access; IDs are never taken from requests (AGENTS.md §8.2).
 */
public final class HouseholdContext {

    private final UUID userId;
    private final UUID householdId;
    private final HouseholdRole role;

    private HouseholdContext(UUID userId, UUID householdId, HouseholdRole role) {
        this.userId = Objects.requireNonNull(userId);
        this.householdId = householdId;
        this.role = role;
    }

    public static HouseholdContext withoutHousehold(UUID userId) {
        return new HouseholdContext(userId, null, null);
    }

    public static HouseholdContext member(UUID userId, UUID householdId, HouseholdRole role) {
        return new HouseholdContext(userId, Objects.requireNonNull(householdId), Objects.requireNonNull(role));
    }

    public UUID userId() {
        return userId;
    }

    public Optional<UUID> householdId() {
        return Optional.ofNullable(householdId);
    }

    public Optional<HouseholdRole> role() {
        return Optional.ofNullable(role);
    }

    public boolean hasHousehold() {
        return householdId != null;
    }

    public boolean isOwner() {
        return role == HouseholdRole.OWNER;
    }

    /** Household ID for MEMBER-level operations; {@code 403 HOUSEHOLD_REQUIRED} when there is none. */
    public UUID requireHouseholdId() {
        if (householdId == null) {
            throw new ForbiddenException(ErrorCode.HOUSEHOLD_REQUIRED);
        }
        return householdId;
    }

    /** Household ID for OWNER-level operations; {@code 403 OWNER_ONLY} for Members (API.md §4.1). */
    public UUID requireOwnerHouseholdId() {
        UUID id = requireHouseholdId();
        if (!isOwner()) {
            throw new ForbiddenException(ErrorCode.OWNER_ONLY);
        }
        return id;
    }
}
