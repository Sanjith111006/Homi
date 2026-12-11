package com.homi.devices.application;

import com.homi.household.domain.events.HouseholdTimezoneChanged;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Schedule times are household-local, so their next runs move with the timezone (API.md §8.3). */
@Component
class DeviceHouseholdListener {

    private final DeviceService devices;

    DeviceHouseholdListener(DeviceService devices) {
        this.devices = devices;
    }

    @EventListener
    void onTimezoneChanged(HouseholdTimezoneChanged event) {
        devices.recomputeSchedules(event.householdId());
    }
}
