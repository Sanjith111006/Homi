package com.homi.tasks.application;

import com.homi.household.application.HouseholdTime;
import com.homi.tasks.domain.Task;
import com.homi.tasks.domain.TaskStatus;
import com.homi.tasks.persistence.TaskRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Recurring-task occurrences (FR-TASK-04): the next occurrence is created when one is completed or
 * its date passes, and missed occurrences do not pile up. Idempotent: the unique
 * {@code (series_id, due_date)} pair means an occurrence is never created twice (NFR-REL-01).
 */
@Component
class TaskOccurrences {

    private final TaskRepository tasks;
    private final TaskSteps steps;
    private final HouseholdTime householdTime;

    TaskOccurrences(TaskRepository tasks, TaskSteps steps, HouseholdTime householdTime) {
        this.tasks = tasks;
        this.steps = steps;
        this.householdTime = householdTime;
    }

    void createNextAfterCompletion(Task completed) {
        if (completed.getSeriesId().isEmpty()) {
            return;
        }
        LocalDate today = householdTime.today(completed.getHouseholdId());
        createIfMissing(completed, completed.getRecurrence().nextOnOrAfter(completed.getDueDate(), today));
    }

    /** Later pending occurrences of the same series, for {@code FUTURE} edits. */
    List<Task> laterPending(Task occurrence) {
        if (occurrence.getSeriesId().isEmpty()) {
            return List.of();
        }
        return tasks.findByHouseholdIdAndUserIdAndSeriesIdAndDueDateGreaterThanEqual(occurrence.getHouseholdId(),
                        occurrence.getUserId(), occurrence.getSeriesId().get(), occurrence.getDueDate()).stream()
                .filter(other -> !other.getId().equals(occurrence.getId()))
                .filter(other -> other.getStatus() == TaskStatus.PENDING)
                .toList();
    }

    /**
     * Daily rollover for one household: in each series only the latest missed occurrence stays
     * overdue (older ones become {@code SKIPPED}), and an occurrence on or after today exists.
     *
     * @return number of occurrences created
     */
    int rollOver(UUID householdId, LocalDate today) {
        Map<UUID, List<Task>> missedBySeries = tasks.findMissedRecurring(householdId, today).stream()
                .collect(Collectors.groupingBy(task -> task.getSeriesId().orElseThrow()));
        int created = 0;
        for (List<Task> missed : missedBySeries.values()) {
            missed.subList(0, missed.size() - 1).forEach(Task::skip);
            Task latestMissed = missed.get(missed.size() - 1);
            boolean hasCurrent = tasks.findLatestDueDate(latestMissed.getSeriesId().get())
                    .filter(latest -> !latest.isBefore(today))
                    .isPresent();
            if (!hasCurrent && createIfMissing(latestMissed,
                    latestMissed.getRecurrence().nextOnOrAfter(latestMissed.getDueDate(), today))) {
                created++;
            }
        }
        return created;
    }

    private boolean createIfMissing(Task template, LocalDate date) {
        if (tasks.existsBySeriesIdAndDueDate(template.getSeriesId().orElseThrow(), date)) {
            return false;
        }
        Task next = template.nextOccurrence(date, householdTime.zone(template.getHouseholdId()));
        tasks.save(next);
        steps.copy(template, next);
        return true;
    }
}
