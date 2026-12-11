package com.homi.devices.application;

import com.homi.devices.domain.DeviceSchedule;
import com.homi.devices.persistence.DeviceScheduleRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Applies due device schedules every minute (US-82). Due rows are claimed with
 * {@code FOR UPDATE SKIP LOCKED} and moved to their next run in the same transaction, so a second
 * run or instance never applies a schedule twice. Missed runs (downtime) are applied once.
 */
@Component
public class DeviceScheduleRunner {

    static final int BATCH_SIZE = 100;
    private static final Logger log = LoggerFactory.getLogger(DeviceScheduleRunner.class);

    private final DeviceScheduleRepository schedules;
    private final DeviceService devices;
    private final TransactionTemplate transactions;
    private final Clock clock;

    DeviceScheduleRunner(DeviceScheduleRepository schedules, DeviceService devices, TransactionTemplate transactions,
                         Clock clock) {
        this.schedules = schedules;
        this.devices = devices;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "PT60S", initialDelayString = "PT45S")
    public void run() {
        Instant now = clock.instant();
        int applied = 0;
        try {
            Integer count;
            do {
                count = transactions.execute(status -> runBatch(now));
                applied += count == null ? 0 : count;
            } while (count != null && count == BATCH_SIZE);
        } catch (RuntimeException failure) {
            log.error("Device schedule run failed", failure);
        }
        if (applied > 0) {
            log.info("Device schedules applied: {}", applied);
        }
    }

    private int runBatch(Instant now) {
        List<DeviceSchedule> due = schedules.claimDue(now, PageRequest.of(0, BATCH_SIZE));
        due.forEach(schedule -> devices.runSchedule(schedule, now));
        return due.size();
    }
}
