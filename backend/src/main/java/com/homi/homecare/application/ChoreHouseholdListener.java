package com.homi.homecare.application;

import com.homi.household.application.HouseholdTime;
import com.homi.household.domain.events.HouseholdTimezoneChanged;
import com.homi.homecare.persistence.ChoreOccurrenceRepository;
import java.time.ZoneId;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Recomputes chore reminder instants when the household timezone changes (API.md §8.3). */
@Component
class ChoreHouseholdListener {

    private final ChoreOccurrenceRepository occurrences;
    private final HouseholdTime householdTime;

    ChoreHouseholdListener(ChoreOccurrenceRepository occurrences, HouseholdTime householdTime) {
        this.occurrences = occurrences;
        this.householdTime = householdTime;
    }

    @EventListener
    void onTimezoneChanged(HouseholdTimezoneChanged event) {
        ZoneId zone = householdTime.zone(event.householdId());
        occurrences.findByHouseholdIdAndRemindAtIsNotNull(event.householdId())
                .forEach(occurrence -> occurrence.recomputeReminder(zone));
    }
}
