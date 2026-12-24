package com.homi.tasks.application;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Public read interface of the tasks module (API.md §9.1), used by intelligence for What's Next
 * and the Morning Briefing. Takes the household and user explicitly; never reads the request.
 */
public interface TaskQueryService {

    /** Pending top-level tasks of the user that are overdue at household-local {@code now}, High priority first. */
    List<TaskSummary> findOverdue(UUID householdId, UUID userId, LocalDateTime now);

    /** Pending timed tasks due after {@code now} and within {@code window} (FR-INT-03: next 60 minutes). */
    List<TaskSummary> findDueWithin(UUID householdId, UUID userId, LocalDateTime now, Duration window);

    /** Pending tasks due on {@code now}'s date (Morning Briefing "today's tasks"), in My Day order. */
    List<TaskSummary> findDueOn(UUID householdId, UUID userId, LocalDateTime now);

    /** The first open (so unlocked) step of each task with at least one step done (FR-INT-03 item 2). */
    List<NextStep> findNextUnlockedSteps(UUID householdId, UUID userId);

    /**
     * Meal plan ID → ID of its cooking task (API.md §7.6 {@code cookingTaskId}). Only the user's own
     * tasks: personal tasks are private (ADR 0016). Meal plans without one are left out.
     */
    Map<UUID, UUID> findCookingTaskIds(UUID householdId, UUID userId, Collection<UUID> mealPlanIds);

    record TaskSummary(UUID taskId, String title, LocalDate dueDate, LocalTime dueTime,
                       String priority) {
    }

    record NextStep(UUID taskId, String taskTitle, UUID stepId, String stepTitle) {
    }
}
