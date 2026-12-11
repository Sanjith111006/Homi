package com.homi.notifications.application;

import com.homi.notifications.domain.NotificationRules;
import com.homi.notifications.persistence.NotificationRepository;
import com.homi.notifications.persistence.PushSubscriptionRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Daily retention for this module (DATABASE.md §12, FR-NOT-02): notifications older than 30 days
 * and push subscriptions unused for 90 days are deleted. Runs at 03:00 UTC (ARCHITECTURE.md §4.5).
 */
@Component
public class NotificationCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(NotificationCleanupJob.class);

    private final NotificationRepository notifications;
    private final PushSubscriptionRepository subscriptions;
    private final Clock clock;

    NotificationCleanupJob(NotificationRepository notifications, PushSubscriptionRepository subscriptions,
                           Clock clock) {
        this.notifications = notifications;
        this.subscriptions = subscriptions;
        this.clock = clock;
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "UTC")
    @Transactional
    public void run() {
        Instant now = clock.instant();
        int deletedNotifications = notifications.deleteCreatedBefore(
                now.minus(Duration.ofDays(NotificationRules.RETENTION_DAYS)));
        int deletedSubscriptions = subscriptions.deleteUnusedSince(
                now.minus(Duration.ofDays(NotificationRules.SUBSCRIPTION_RETENTION_DAYS)));
        log.info("Notification cleanup: {} notifications, {} push subscriptions deleted", deletedNotifications,
                deletedSubscriptions);
    }
}
