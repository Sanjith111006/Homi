package com.homi.pantry.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.homi.household.application.HouseholdDirectory;
import com.homi.pantry.domain.PantryBatch;
import com.homi.pantry.domain.PantryStatusRules;
import com.homi.pantry.persistence.PantryBatchRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The pantry's daily expiry check (FR-NOT-07, PRD §R6): after 00:05 household time, publishes
 * {@link PantryItemExpiringSoon} for every batch with stock that expires today or in the next
 * {@link PantryStatusRules#EXPIRING_SOON_DAYS} days and whose expiry was not acknowledged with
 * "Keep". Runs every 15 minutes and does each household once per local day; one household
 * failing does not stop the others.
 */
@Component
public class PantryExpiryJob {

    static final LocalTime DAILY_RUN_TIME = LocalTime.of(0, 5);
    private static final Logger log = LoggerFactory.getLogger(PantryExpiryJob.class);

    private final HouseholdDirectory directory;
    private final PantryBatchRepository batches;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transactions;
    private final Clock clock;
    /** Household → the local day already checked. In memory: R6 de-duplicates after a restart. */
    private final Map<UUID, LocalDate> checked = new ConcurrentHashMap<>();

    PantryExpiryJob(HouseholdDirectory directory, PantryBatchRepository batches, ApplicationEventPublisher events,
            TransactionTemplate transactions, Clock clock) {
        this.directory = directory;
        this.batches = batches;
        this.events = events;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "PT15M", initialDelayString = "PT2M")
    public void run() {
        int published = 0;
        for (Map.Entry<UUID, String> household : directory.listTimezones().entrySet()) {
            try {
                published += runFor(household.getKey(), ZoneId.of(household.getValue()));
            } catch (RuntimeException failure) {
                log.error("Pantry expiry check failed for household {}", household.getKey(), failure);
            }
        }
        if (published > 0) {
            log.info("Pantry expiry check: {} expiring batches", published);
        }
    }

    /** @return the number of events published; 0 if this household's day was already checked or has not started */
    int runFor(UUID householdId, ZoneId zone) {
        LocalDateTime localNow = LocalDateTime.ofInstant(clock.instant(), zone);
        if (localNow.toLocalTime().isBefore(DAILY_RUN_TIME)) {
            return 0;
        }
        LocalDate today = localNow.toLocalDate();
        if (today.equals(checked.get(householdId))) {
            return 0;
        }
        Integer count = transactions.execute(status -> {
            List<PantryBatch> expiring = batches.findExpiring(householdId, today,
                    today.plusDays(PantryStatusRules.EXPIRING_SOON_DAYS));
            int published = 0;
            for (PantryBatch batch : expiring) {
                if (batch.getExpiryAcknowledgedAt() == null) {
                    events.publishEvent(new PantryItemExpiringSoon(householdId, batch.getPantryItemId(),
                            batch.getId(), batch.getExpiryDate()));
                    published++;
                }
            }
            return published;
        });
        checked.put(householdId, today);
        return count == null ? 0 : count;
    }
}
