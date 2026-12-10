package com.homi.household.application;

import com.homi.household.domain.HouseholdRules;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Household-local time for other modules (ARCHITECTURE.md §4.6): user-picked dates and times are
 * interpreted in the household timezone, always from the injected clock.
 */
@Component
public class HouseholdTime {

    private final HouseholdDirectory directory;
    private final Clock clock;

    HouseholdTime(HouseholdDirectory directory, Clock clock) {
        this.directory = directory;
        this.clock = clock;
    }

    public ZoneId zone(UUID householdId) {
        return ZoneId.of(directory.findHousehold(householdId)
                .map(HouseholdDirectory.HouseholdInfo::timezone)
                .orElse(HouseholdRules.DEFAULT_TIMEZONE));
    }

    public LocalDateTime now(UUID householdId) {
        return LocalDateTime.ofInstant(clock.instant(), zone(householdId));
    }

    public LocalDate today(UUID householdId) {
        return now(householdId).toLocalDate();
    }
}
