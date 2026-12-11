package com.homi.notifications.application;

import java.util.Optional;
import java.util.UUID;

/**
 * Public interface of the notifications module for all modules and jobs (API.md §9.1). Runs in the
 * caller's transaction; the push is sent only after that transaction commits (ARCHITECTURE.md §4.4),
 * so a rolled-back action never notifies anyone and a failing push never rolls back the action.
 */
public interface NotificationService {

    /**
     * Saves the notification in the in-app centre unless one with the same dedupe key exists.
     *
     * @return the new notification's ID, or empty when it was a duplicate
     */
    Optional<UUID> notify(NewNotification notification);
}
