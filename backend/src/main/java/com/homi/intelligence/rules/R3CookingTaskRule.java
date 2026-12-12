package com.homi.intelligence.rules;

import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.common.web.ActionBatchRecorder.ChangeType;
import com.homi.common.web.ActionBatchRecorder.RecordedChange;
import com.homi.intelligence.application.RuleRunner;
import com.homi.intelligence.application.RuleRunner.Outcome;
import com.homi.intelligence.application.UndoTargets;
import com.homi.intelligence.domain.RuleId;
import com.homi.recipes.application.RecipeQueryService;
import com.homi.recipes.application.RecipeScheduled;
import com.homi.tasks.application.TaskCommandService;
import com.homi.tasks.application.TaskCommandService.RuleTask;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * R3 (PRD §9.8.2, J2): planning a meal creates a "Cook …" task for whoever planned it, at the
 * chosen time, with a 30-minute reminder, in the same transaction. Idempotent by
 * {@code R3:meal_plan:{id}} (the tasks module returns the existing task for a used key).
 */
@Component
class R3CookingTaskRule {

    /** PRD R3: remind 30 minutes before cooking. */
    static final int REMINDER_MINUTES = 30;
    private static final int MAX_TITLE_LENGTH = 120;

    private final RuleRunner runner;
    private final TaskCommandService tasks;
    private final RecipeQueryService recipes;
    private final LinkedChangeWriter changes;

    R3CookingTaskRule(RuleRunner runner, TaskCommandService tasks, RecipeQueryService recipes,
                      LinkedChangeWriter changes) {
        this.runner = runner;
        this.tasks = tasks;
        this.recipes = recipes;
        this.changes = changes;
    }

    @EventListener
    void on(RecipeScheduled event) {
        runner.runInTransaction(RuleId.R3, event, event.householdId(), event.actionBatchId(), () -> apply(event));
    }

    private Outcome apply(RecipeScheduled event) {
        String sourceKey = "R3:meal_plan:" + event.mealPlanId();
        String recipeName = recipes.mealPlanNames(event.householdId(), List.of(event.mealPlanId()))
                .getOrDefault(event.mealPlanId(), "your meal");
        Integer reminder = event.plannedTime() == null ? null : REMINDER_MINUTES;
        UUID taskId = tasks.createRuleTask(new RuleTask(event.householdId(), event.userId(), sourceKey,
                title(recipeName), event.plannedDate(), event.plannedTime(), reminder, event.mealPlanId()));
        // Recorded as an update of the meal plan's tasks, with the meal plan ID, because undo removes
        // the task through TaskCommandService.deleteByMealPlan (a CREATE change carries no state).
        changes.record(event.actionBatchId(), new RecordedChange(ChangeModule.TASKS, ChangeType.UPDATE,
                UndoTargets.MEAL_PLAN_TASKS, taskId,
                Map.of(UndoTargets.MEAL_PLAN_ID, event.mealPlanId().toString()), summary(event),
                LinkedChangeWriter.taskPath(taskId)));
        return Outcome.applied(sourceKey + " task " + taskId);
    }

    private static String summary(RecipeScheduled event) {
        if (event.plannedTime() == null) {
            return "Scheduled cooking in My Day";
        }
        return "Scheduled cooking at " + LinkedChangeWriter.time(event.plannedTime()) + " in My Day, reminder at "
                + LinkedChangeWriter.time(event.plannedTime().minusMinutes(REMINDER_MINUTES));
    }

    private static String title(String recipeName) {
        String title = "Cook " + recipeName;
        return title.length() <= MAX_TITLE_LENGTH ? title : title.substring(0, MAX_TITLE_LENGTH);
    }
}
