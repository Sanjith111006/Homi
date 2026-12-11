package com.homi.common.jobs;

import com.homi.database.RetentionCleanup;
import java.time.Clock;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * The daily cleanup job (ARCHITECTURE.md §4.5): at 03:00 UTC, applies every retention rule of
 * DATABASE.md §12 through {@link RetentionCleanup}, including notifications, refresh tokens,
 * idempotency keys and unused push subscriptions. Safe to run twice.
 */
@Component
public class DailyCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(DailyCleanupJob.class);

    private final RetentionCleanup retentionCleanup;
    private final Clock clock;

    DailyCleanupJob(RetentionCleanup retentionCleanup, Clock clock) {
        this.retentionCleanup = retentionCleanup;
        this.clock = clock;
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "UTC")
    public void run() {
        long started = clock.millis();
        Map<String, Integer> deleted = retentionCleanup.run(clock.instant());
        log.info("Daily cleanup in {} ms: {}", clock.millis() - started, deleted);
    }
}
