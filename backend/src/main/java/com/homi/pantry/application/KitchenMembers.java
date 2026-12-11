package com.homi.pantry.application;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.homi.common.web.UserRef;
import com.homi.household.application.HouseholdDirectory;

/** Resolves user IDs to {@link UserRef}s for one household; anyone else is a "Former member" (DR-03). */
public final class KitchenMembers {

    private final Map<UUID, UserRef> members;

    private KitchenMembers(Map<UUID, UserRef> members) {
        this.members = members;
    }

    public static KitchenMembers of(HouseholdDirectory directory, UUID householdId) {
        return new KitchenMembers(directory.listMembers(householdId).stream()
                .collect(Collectors.toMap(HouseholdDirectory.MemberInfo::userId,
                        member -> UserRef.member(member.userId(), member.name(), member.colourIndex()),
                        (first, second) -> first)));
    }

    /** {@code null} for {@code null} (a rule or the system); a former-member ref for someone who left. */
    public UserRef ref(UUID userId) {
        return userId == null ? null : members.getOrDefault(userId, UserRef.former());
    }
}
