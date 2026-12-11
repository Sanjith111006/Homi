package com.homi.notifications.application;

import java.util.UUID;

/**
 * A notification to create through {@link NotificationService} (API.md §9.1).
 *
 * @param linkPath  in-app route to open, starting with {@code /}, or {@code null}
 * @param dedupeKey unique per recipient and event, e.g. {@code TASK_REMINDER:{taskId}:{remindAt}};
 *                  a second notification with the same key is skipped (FR-NOT-06)
 */
public record NewNotification(UUID householdId, UUID userId, NotificationType type, String title, String body,
                              String linkPath, String dedupeKey) {
}
