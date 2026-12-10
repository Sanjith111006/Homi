package com.homi.tasks.application;

import com.homi.household.application.HouseholdTime;
import com.homi.household.domain.events.HouseholdTimezoneChanged;
import com.homi.household.domain.events.MemberRemoved;
import com.homi.tasks.persistence.TaskRepository;
import java.time.ZoneId;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Reacts to household changes inside the same transaction (DATABASE.md §5.1, API.md §8.3). */
@Component
class TaskHouseholdListener {

    private final TaskRepository tasks;
    private final HouseholdTime householdTime;

    TaskHouseholdListener(TaskRepository tasks, HouseholdTime householdTime) {
        this.tasks = tasks;
        this.householdTime = householdTime;
    }

    /** A member who leaves or is removed loses their personal tasks in that household. */
    @EventListener
    void onMemberRemoved(MemberRemoved event) {
        tasks.deleteByHouseholdIdAndUserId(event.householdId(), event.userId());
    }

    /** Reminder instants depend on the household timezone, so they are recomputed. */
    @EventListener
    void onTimezoneChanged(HouseholdTimezoneChanged event) {
        ZoneId zone = householdTime.zone(event.householdId());
        tasks.findByHouseholdIdAndRemindAtIsNotNull(event.householdId())
                .forEach(task -> task.recomputeReminder(zone));
    }
}
