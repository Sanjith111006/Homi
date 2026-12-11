package com.homi.homecare.application;

import com.homi.homecare.domain.ChoreOccurrence;
import com.homi.homecare.persistence.ChoreOccurrenceRepository;
import com.homi.homecare.persistence.ChoreRepository;
import com.homi.notifications.application.NewNotification;
import com.homi.notifications.application.NotificationType;
import com.homi.notifications.application.ReminderSource;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/**
 * "Chore due" reminders for the notifications dispatcher (FR-NOT-01, FR-NOT-05). Only the assignee
 * is reminded; an unassigned chore's reminder is marked handled without notifying anyone.
 */
@Component
class ChoreReminders implements ReminderSource {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final ChoreOccurrenceRepository occurrences;
    private final ChoreRepository chores;

    ChoreReminders(ChoreOccurrenceRepository occurrences, ChoreRepository chores) {
        this.occurrences = occurrences;
        this.chores = chores;
    }

    @Override
    public List<NewNotification> claimDue(Instant now, int limit) {
        List<ChoreOccurrence> due = occurrences.findDueReminders(now, PageRequest.of(0, limit));
        due.forEach(occurrence -> occurrence.markReminderSent(now));
        return due.stream()
                .filter(occurrence -> occurrence.getAssigneeUserId().isPresent())
                .flatMap(occurrence -> reminder(occurrence).stream())
                .toList();
    }

    private Optional<NewNotification> reminder(ChoreOccurrence occurrence) {
        return chores.findByIdAndHouseholdId(occurrence.getChoreId(), occurrence.getHouseholdId())
                .map(chore -> new NewNotification(occurrence.getHouseholdId(),
                        occurrence.getAssigneeUserId().orElseThrow(), NotificationType.CHORE_DUE,
                        "Chore due: " + chore.getTitle(), body(occurrence), "/homecare",
                        key(occurrence)));
    }

    private static String body(ChoreOccurrence occurrence) {
        return occurrence.getDueTime() == null ? null : "Due at " + TIME.format(occurrence.getDueTime());
    }

    private static String key(ChoreOccurrence occurrence) {
        return NotificationType.CHORE_DUE + ":" + occurrence.getId() + ":" + occurrence.getDueDate() + ":"
                + occurrence.getDueTime() + ":" + occurrence.getAssigneeUserId().orElseThrow();
    }
}
