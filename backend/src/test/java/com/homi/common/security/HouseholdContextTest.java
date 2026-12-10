package com.homi.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.ForbiddenException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HouseholdContextTest {

    private final UUID userId = UUID.randomUUID();
    private final UUID householdId = UUID.randomUUID();

    @Test
    void requiresAHouseholdForMemberLevelAccess_FR_HH_01() {
        assertThatThrownBy(() -> HouseholdContext.withoutHousehold(userId).requireHouseholdId())
                .isInstanceOf(ForbiddenException.class)
                .extracting(error -> ((ForbiddenException) error).code())
                .isEqualTo(ErrorCode.HOUSEHOLD_REQUIRED);
    }

    @Test
    void requiresTheOwnerRoleForOwnerLevelAccess() {
        HouseholdContext member = HouseholdContext.member(userId, householdId, HouseholdRole.MEMBER);
        HouseholdContext owner = HouseholdContext.member(userId, householdId, HouseholdRole.OWNER);

        assertThatThrownBy(member::requireOwnerHouseholdId)
                .extracting(error -> ((ForbiddenException) error).code())
                .isEqualTo(ErrorCode.OWNER_ONLY);
        assertThat(owner.requireOwnerHouseholdId()).isEqualTo(householdId);
    }
}
