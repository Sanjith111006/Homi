package com.homi.accounts.application;

import com.homi.common.security.HouseholdRole;
import java.time.LocalTime;
import java.util.UUID;

/** Read model of the current user and their membership (API.md §7.3 {@code Me}). */
public record MeView(UUID id, String name, String email, LocalTime briefingTime,
                     HouseholdMembershipReader.Membership membership) {

    public HouseholdRole role() {
        return membership == null ? null : membership.role();
    }
}
