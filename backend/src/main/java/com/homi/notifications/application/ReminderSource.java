package com.homi.notifications.application;

import java.time.Instant;
import java.util.List;

/**
 * Port implemented by modules that own reminders (tasks, homecare) so the reminder dispatcher never
 * reads their tables (ARCHITECTURE.md §4.3, §4.5).
 */
public interface ReminderSource {

    /**
     * Returns reminders due at or before {@code now} that were not sent, and marks them sent in the
     * caller's transaction, so a reminder is claimed once. At most {@code limit} are returned.
     */
    List<NewNotification> claimDue(Instant now, int limit);
}
