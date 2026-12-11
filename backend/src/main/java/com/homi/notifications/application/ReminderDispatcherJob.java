package com.homi.notifications.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Reminder dispatcher (ARCHITECTURE.md §4.5, FR-NOT-05): every 60 seconds, claims due reminders from
 * every {@link ReminderSource} and creates their notifications in one transaction per source; pushes
 * go out after commit. Dedupe keys make a repeated run harmless (FR-NOT-06, NFR-REL-01).
 */
@Component
public class ReminderDispatcherJob {

    /** Upper bound per source per run, so one run stays short. */
    static final int BATCH_SIZE = 500;
    private static final Logger log = LoggerFactory.getLogger(ReminderDispatcherJob.class);

    private final List<ReminderSource> sources;
    private final NotificationService notifications;
    private final TransactionTemplate transactions;
    private final Clock clock;

    ReminderDispatcherJob(List<ReminderSource> sources, NotificationService notifications,
                          TransactionTemplate transactions, Clock clock) {
        this.sources = sources;
        this.notifications = notifications;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "PT60S", initialDelayString = "PT30S")
    public void run() {
        Instant now = clock.instant();
        int created = 0;
        for (ReminderSource source : sources) {
            try {
                Integer count = transactions.execute(status -> dispatch(source, now));
                created += count == null ? 0 : count;
            } catch (RuntimeException failure) {
                log.error("Reminder dispatch failed for {}", source.getClass().getSimpleName(), failure);
            }
        }
        if (created > 0) {
            log.info("Reminder dispatcher: {} notifications created", created);
        }
    }

    private int dispatch(ReminderSource source, Instant now) {
        int created = 0;
        for (NewNotification reminder : source.claimDue(now, BATCH_SIZE)) {
            if (notifications.notify(reminder).isPresent()) {
                created++;
            }
        }
        return created;
    }
}
