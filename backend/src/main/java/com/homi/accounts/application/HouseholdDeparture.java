package com.homi.accounts.application;

import java.util.UUID;

/**
 * Port through which {@code accounts} takes a user out of their household before deleting the
 * account (DR-03). Implemented by the {@code household} module, so {@code accounts} does not
 * depend on it.
 */
public interface HouseholdDeparture {

    /**
     * Runs in the caller's transaction: a Member is removed, a sole member's household is deleted,
     * and an Owner with other members is refused with {@code 409 OWNER_MUST_TRANSFER}. Does nothing
     * for a user without a household.
     */
    void leaveForAccountDeletion(UUID userId);
}
