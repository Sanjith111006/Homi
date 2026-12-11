package com.homi.notifications.application;

import java.time.Instant;
import java.util.UUID;

/** API.md §7.7 {@code Notification}. */
public record NotificationView(UUID id, NotificationType type, String title, String body, String targetPath,
                               boolean read, Instant createdAt) {
}
