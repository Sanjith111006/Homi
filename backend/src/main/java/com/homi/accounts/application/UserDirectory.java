package com.homi.accounts.application;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Public interface of {@code accounts} for other modules: display names for attribution. */
public interface UserDirectory {

    /** Names of the given users; users that no longer exist are absent from the map. */
    Map<UUID, String> findNames(Collection<UUID> userIds);
}
