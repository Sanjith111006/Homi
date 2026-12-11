package com.homi.notifications.application;

import java.util.UUID;

/** Internal: a notification row was inserted; its push goes out after the transaction commits. */
record NotificationCreated(UUID notificationId) {
}
