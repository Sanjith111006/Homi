package com.homi.household.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.homi.common.security.HouseholdRole;
import com.homi.household.application.HouseholdView;
import com.homi.household.domain.Cuisine;
import com.homi.household.domain.Diet;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** API.md §7.3 {@code Household}. {@code inviteCode} is omitted for Members (API.md §4.2). */
public record HouseholdResponse(
        UUID id,
        String name,
        String timezone,
        Diet dietaryPreference,
        List<Cuisine> preferredCuisines,
        @JsonInclude(JsonInclude.Include.NON_NULL) String inviteCode,
        List<Member> members,
        int version) {

    /** API.md §7.3 {@code HouseholdMember}. */
    public record Member(UUID userId, String name, HouseholdRole role, int colourIndex, Instant joinedAt,
                         @JsonProperty("isCurrentUser") boolean isCurrentUser) {
    }

    static HouseholdResponse from(HouseholdView view) {
        return new HouseholdResponse(view.id(), view.name(), view.timezone(), view.dietaryPreference(),
                view.preferredCuisines(), view.inviteCode(),
                view.members().stream()
                        .map(member -> new Member(member.userId(), member.name(), member.role(),
                                member.colourIndex(), member.joinedAt(), member.isCurrentUser()))
                        .toList(),
                view.version());
    }
}
