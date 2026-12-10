package com.homi.accounts.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.homi.accounts.application.MeView;
import com.homi.common.security.HouseholdRole;
import java.time.LocalTime;
import java.util.UUID;

/** API.md §7.3 {@code Me}. {@code household} is {@code null} until the user joins one (onboarding). */
public record MeResponse(
        UUID id,
        String name,
        String email,
        @JsonFormat(pattern = "HH:mm") LocalTime briefingTime,
        HouseholdSummary household,
        HouseholdRole role,
        Integer colourIndex) {

    /** API.md §7.3 {@code HouseholdSummary}. */
    public record HouseholdSummary(UUID id, String name, String timezone) {
    }

    static MeResponse from(MeView view) {
        var membership = view.membership();
        return new MeResponse(view.id(), view.name(), view.email(), view.briefingTime(),
                membership == null ? null
                        : new HouseholdSummary(membership.householdId(), membership.householdName(),
                                membership.timezone()),
                view.role(),
                membership == null ? null : membership.colourIndex());
    }
}
