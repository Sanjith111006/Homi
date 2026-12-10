package com.homi.tasks.domain.events;

import com.homi.common.events.DomainEvent;
import java.util.UUID;

/**
 * A task or step was completed (API.md §9.2). Delivered after commit; used by R4 (cooking task:
 * {@code mealPlanId}) and R7 ({@code nextStepId}). Nullable fields are absent when not applicable.
 *
 * @param taskId       the task or step that was completed
 * @param parentTaskId the parent when {@code taskId} is a step
 * @param nextStepId   the step that became unlocked, if any
 */
public record TaskCompleted(UUID householdId, UUID userId, UUID taskId, UUID parentTaskId, UUID mealPlanId,
                            UUID nextStepId) implements DomainEvent {
}
