package com.homi.common.security;

import java.util.UUID;

/**
 * Port used by the authentication filter to check that a token's user still exists.
 * Implemented by the {@code accounts} module.
 */
public interface UserAccountLookup {

    boolean exists(UUID userId);
}
