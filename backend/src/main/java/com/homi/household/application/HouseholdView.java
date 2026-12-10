package com.homi.household.application;

import com.homi.common.security.HouseholdRole;
import com.homi.household.domain.Cuisine;
import com.homi.household.domain.Diet;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Read model of a household for the current user (API.md §7.3 {@code Household}).
 * {@code inviteCode} is {@code null} unless the current user is the Owner (API.md §4.2).
 */
public record HouseholdView(UUID id, String name, String timezone, Diet dietaryPreference,
                            List<Cuisine> preferredCuisines, String inviteCode, List<Member> members,
                            int version) {

    /** API.md §7.3 {@code HouseholdMember}. No email (API1). */
    public record Member(UUID userId, String name, HouseholdRole role, int colourIndex, Instant joinedAt,
                         boolean isCurrentUser) {
    }
}
