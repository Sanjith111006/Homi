package com.homi.notifications.application;

/** DATABASE.md §2.5 {@code notification_type} (FR-NOT-01). Part of the public {@link NotificationService} contract. */
public enum NotificationType {
    TASK_REMINDER,
    CHORE_DUE,
    CHORE_MISSED,
    EXPIRY_ALERT,
    LOW_STOCK,
    COOKING_REMINDER,
    MORNING_BRIEFING,
    HOUSEHOLD
}
