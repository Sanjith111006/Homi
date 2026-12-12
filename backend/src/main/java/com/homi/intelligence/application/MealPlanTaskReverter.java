package com.homi.intelligence.application;

import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.common.web.ActionBatchRecorder.ChangeType;
import com.homi.intelligence.domain.ActionBatchChange;
import com.homi.tasks.application.TaskCommandService;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Undoes R3: deletes the cooking task created for a meal plan. A task the user already deleted
 * is simply gone, so there is nothing left to undo.
 */
@Component
class MealPlanTaskReverter implements ChangeReverter {

    private final TaskCommandService tasks;

    MealPlanTaskReverter(TaskCommandService tasks) {
        this.tasks = tasks;
    }

    @Override
    public boolean supports(ActionBatchChange change) {
        return change.getModule() == ChangeModule.TASKS && change.getChangeType() == ChangeType.UPDATE
                && UndoTargets.MEAL_PLAN_TASKS.equals(change.getTargetTable())
                && change.getPreviousState() != null
                && change.getPreviousState().get(UndoTargets.MEAL_PLAN_ID) != null;
    }

    @Override
    public void revert(UUID householdId, UUID userId, ActionBatchChange change) {
        UUID mealPlanId = UUID.fromString(String.valueOf(change.getPreviousState().get(UndoTargets.MEAL_PLAN_ID)));
        tasks.deleteByMealPlan(householdId, mealPlanId);
    }
}
