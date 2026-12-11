package com.homi.homecare.application;

import com.homi.household.application.HouseholdDirectory;
import com.homi.homecare.domain.Chore;
import com.homi.homecare.domain.ChoreOccurrence;
import com.homi.homecare.domain.OccurrenceStatus;
import com.homi.homecare.domain.events.ChoreMissed;
import com.homi.homecare.persistence.ChoreOccurrenceRepository;
import com.homi.homecare.persistence.ChoreRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Daily household rollover for chores (ARCHITECTURE.md §4.5, FR-NOT-07): after 00:05 household
 * time, mark yesterday's unfinished occurrences Missed (FR-CHORE-03, publishing {@code ChoreMissed}
 * for R11) and keep 7 days of occurrences generated. Idempotent; one household failing does not
 * stop the others.
 */
@Component
public class ChoreRolloverJob {

    /** FR-NOT-07: daily checks run at 00:05 household local time. */
    static final LocalTime DAILY_RUN_TIME = LocalTime.of(0, 5);
    private static final Logger log = LoggerFactory.getLogger(ChoreRolloverJob.class);

    private final HouseholdDirectory directory;
    private final ChoreRepository chores;
    private final ChoreOccurrenceRepository occurrences;
    private final ChoreOccurrences generator;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transactions;
    private final Clock clock;

    ChoreRolloverJob(HouseholdDirectory directory, ChoreRepository chores, ChoreOccurrenceRepository occurrences,
                     ChoreOccurrences generator, ApplicationEventPublisher events, TransactionTemplate transactions,
                     Clock clock) {
        this.directory = directory;
        this.chores = chores;
        this.occurrences = occurrences;
        this.generator = generator;
        this.events = events;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "PT15M", initialDelayString = "PT1M")
    public void run() {
        long started = clock.millis();
        int missed = 0;
        int created = 0;
        for (Map.Entry<UUID, String> household : directory.listTimezones().entrySet()) {
            try {
                int[] counts = transactions.execute(status -> rollOver(household.getKey(),
                        ZoneId.of(household.getValue())));
                if (counts != null) {
                    missed += counts[0];
                    created += counts[1];
                }
            } catch (RuntimeException failure) {
                log.error("Chore rollover failed for household {}", household.getKey(), failure);
            }
        }
        log.info("Chore rollover: {} missed, {} occurrences created in {} ms", missed, created,
                clock.millis() - started);
    }

    private int[] rollOver(UUID householdId, ZoneId zone) {
        LocalDateTime localNow = LocalDateTime.ofInstant(clock.instant(), zone);
        LocalDate today = localNow.toLocalTime().isBefore(DAILY_RUN_TIME)
                ? localNow.toLocalDate().minusDays(1) : localNow.toLocalDate();
        List<ChoreOccurrence> overdue = occurrences.findByHouseholdIdAndStatusAndDueDateBefore(householdId,
                OccurrenceStatus.PENDING, today);
        overdue.forEach(occurrence -> {
            occurrence.markMissed();
            // Delivered to R11 after commit (API.md §9.2)
            events.publishEvent(new ChoreMissed(householdId, occurrence.getId(), occurrence.getChoreId(),
                    occurrence.getAssigneeUserId().orElse(null)));
        });
        int created = 0;
        for (Chore chore : chores.findByHouseholdIdAndActiveTrue(householdId)) {
            created += generator.generate(chore, today, zone);
        }
        return new int[] {overdue.size(), created};
    }
}
