package com.homi.accounts.application;

import java.util.Set;
import java.util.UUID;

/**
 * Public interface of {@code accounts} for the notifications module: which notification types a
 * user turned off (US-74). Types are the {@code notification_type} names of DATABASE.md §2.5.
 */
public interface NotificationPreferences {

    Set<String> findDisabledTypes(UUID userId);

    void replaceDisabledTypes(UUID userId, Set<String> disabledTypes);
}
