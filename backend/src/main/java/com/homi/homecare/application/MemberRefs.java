package com.homi.homecare.application;

import com.homi.common.web.UserRef;
import com.homi.household.application.HouseholdDirectory;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Resolves user IDs to {@link UserRef}s for one household; anyone not a current member is "Former member". */
final class MemberRefs {

    private final Map<UUID, UserRef> members;

    private MemberRefs(Map<UUID, UserRef> members) {
        this.members = members;
    }

    static MemberRefs of(HouseholdDirectory directory, UUID householdId) {
        return new MemberRefs(directory.listMembers(householdId).stream()
                .collect(Collectors.toMap(HouseholdDirectory.MemberInfo::userId,
                        member -> UserRef.member(member.userId(), member.name(), member.colourIndex()),
                        (first, second) -> first)));
    }

    /** {@code null} for {@code null} (unassigned); a former-member ref for someone who left. */
    UserRef ref(UUID userId) {
        if (userId == null) {
            return null;
        }
        return members.getOrDefault(userId, UserRef.former());
    }

    /** A ref that is never null, for attribution fields such as {@code createdBy}. */
    UserRef attribution(UUID userId) {
        return userId == null ? UserRef.former() : ref(userId);
    }

    boolean isMember(UUID userId) {
        return members.containsKey(userId);
    }

    Map<UUID, UserRef> all() {
        return members.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

}
