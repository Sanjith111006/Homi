package com.homi.tasks.application;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Public command interface of the tasks module (API.md §9.1), used by intelligence rules
 * (R3, R10). Commands run in the caller's transaction.
 */
public interface TaskCommandService {

    /**
     * Creates a {@code RULE} task, idempotent by {@code sourceKey} (FR-INT-01): a second call with
     * the same key returns the existing task's ID and creates nothing.
     */
    UUID createRuleTask(RuleTask request);

    /** Deletes the cooking task of a meal plan, if any; returns the deleted task IDs (for undo). */
    List<UUID> deleteByMealPlan(UUID householdId, UUID mealPlanId);

    /**
     * @param sourceKey e.g. {@code R3:meal_plan:{id}}
     * @param mealPlanId nullable; links a cooking task to its meal (J2)
     * @param reminderOffsetMinutes nullable; 5, 15, 30 or 60 and only with a due time
     */
    record RuleTask(UUID householdId, UUID userId, String sourceKey, String title, LocalDate dueDate,
                    LocalTime dueTime, Integer reminderOffsetMinutes, UUID mealPlanId) {
    }
}
