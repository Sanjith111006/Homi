package com.homi.common.security;

import java.util.Optional;
import java.util.UUID;

/**
 * Port used by the authentication filter to load a user's membership. Implemented by the
 * {@code household} module, so {@code common} depends on no business module (ARCHITECTURE.md §4.3).
 */
public interface MembershipLookup {

    Optional<Membership> findMembership(UUID userId);

    record Membership(UUID householdId, HouseholdRole role) {
    }
}
