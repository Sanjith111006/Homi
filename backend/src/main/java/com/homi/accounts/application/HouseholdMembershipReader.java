package com.homi.accounts.application;

import com.homi.common.security.HouseholdRole;
import java.util.Optional;
import java.util.UUID;

/**
 * Port through which {@code accounts} reads the current user's membership for {@code Me}.
 * Implemented by the {@code household} module, so {@code accounts} does not depend on it.
 */
public interface HouseholdMembershipReader {

    Optional<Membership> findForUser(UUID userId);

    record Membership(UUID householdId, String householdName, String timezone, HouseholdRole role,
                      int colourIndex) {
    }
}
