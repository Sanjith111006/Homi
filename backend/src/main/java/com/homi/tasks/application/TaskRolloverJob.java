package com.homi.tasks.application;

import com.homi.household.application.HouseholdDirectory;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Daily household rollover for tasks (ARCHITECTURE.md §4.5, FR-NOT-07): every 15 minutes, for each
 * household whose local time has passed 00:05, generate the next recurring occurrences. Idempotent,
 * so running it again on the same day changes nothing. One household failing does not stop others.
 */
@Component
public class TaskRolloverJob {

    /** FR-NOT-07: daily checks run at 00:05 household local time. */
    static final LocalTime DAILY_RUN_TIME = LocalTime.of(0, 5);
    private static final Logger log = LoggerFactory.getLogger(TaskRolloverJob.class);

    private final HouseholdDirectory directory;
    private final TaskOccurrences occurrences;
    private final TransactionTemplate transactions;
    private final Clock clock;

    TaskRolloverJob(HouseholdDirectory directory, TaskOccurrences occurrences, TransactionTemplate transactions,
                    Clock clock) {
        this.directory = directory;
        this.occurrences = occurrences;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "PT15M", initialDelayString = "PT1M")
    public void run() {
        long started = clock.millis();
        int households = 0;
        int created = 0;
        for (Map.Entry<UUID, String> household : directory.listTimezones().entrySet()) {
            try {
                Integer count = transactions.execute(status -> rollOver(household.getKey(), household.getValue()));
                created += count == null ? 0 : count;
                households++;
            } catch (RuntimeException failure) {
                log.error("Task rollover failed for household {}", household.getKey(), failure);
            }
        }
        log.info("Task rollover: {} households, {} occurrences created in {} ms", households, created,
                clock.millis() - started);
    }

    private int rollOver(UUID householdId, String timezone) {
        LocalDateTime localNow = LocalDateTime.ofInstant(clock.instant(), ZoneId.of(timezone));
        // Before 00:05 the previous day is still the one to roll over to
        LocalDate today = localNow.toLocalTime().isBefore(DAILY_RUN_TIME)
                ? localNow.toLocalDate().minusDays(1) : localNow.toLocalDate();
        return occurrences.rollOver(householdId, today);
    }
}
