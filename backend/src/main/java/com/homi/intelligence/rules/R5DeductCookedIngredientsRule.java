package com.homi.intelligence.rules;

import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.common.web.ActionBatchRecorder.ChangeType;
import com.homi.common.web.ActionBatchRecorder.RecordedChange;
import com.homi.household.application.HouseholdTime;
import com.homi.intelligence.application.RuleRunner;
import com.homi.intelligence.application.RuleRunner.Outcome;
import com.homi.intelligence.application.UndoTargets;
import com.homi.intelligence.domain.RuleId;
import com.homi.pantry.application.PantryCommandService;
import com.homi.pantry.application.PantryCommandService.Deduction;
import com.homi.pantry.application.PantryQueryService;
import com.homi.pantry.application.PantryChangeReason;
import com.homi.recipes.application.MealCookedConfirmed;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * R5 (PRD §9.8.2, ARCHITECTURE.md §6.3): the confirmed amounts come out of the pantry, earliest
 * expiry first (FR-PAN-07), in the confirmation's transaction. An item that becomes low then
 * triggers R1 in the same transaction. Runs once per meal plan, because cooked confirmation is
 * idempotent and only possible while the plan is Planned.
 */
@Component
class R5DeductCookedIngredientsRule {

    private final RuleRunner runner;
    private final PantryCommandService pantryCommands;
    private final PantryQueryService pantry;
    private final HouseholdTime householdTime;
    private final LinkedChangeWriter changes;

    R5DeductCookedIngredientsRule(RuleRunner runner, PantryCommandService pantryCommands, PantryQueryService pantry,
                                  HouseholdTime householdTime, LinkedChangeWriter changes) {
        this.runner = runner;
        this.pantryCommands = pantryCommands;
        this.pantry = pantry;
        this.householdTime = householdTime;
        this.changes = changes;
    }

    @EventListener
    void on(MealCookedConfirmed event) {
        runner.runInTransaction(RuleId.R5, event, event.householdId(), event.actionBatchId(), () -> apply(event));
    }

    private Outcome apply(MealCookedConfirmed event) {
        LocalDate today = householdTime.today(event.householdId());
        int deducted = 0;
        for (MealCookedConfirmed.Deduction line : event.deductions()) {
            if (line.quantity().signum() <= 0) {
                continue;
            }
            Deduction result = pantryCommands.deduct(event.householdId(), event.userId(), line.ingredientId(),
                    line.quantity(), line.unit(), PantryChangeReason.COOKED, event.actionBatchId(), today);
            if (result.outcome() == Deduction.Outcome.DEDUCTED || result.outcome() == Deduction.Outcome.CLAMPED) {
                deducted++;
                changes.record(event.actionBatchId(), new RecordedChange(ChangeModule.PANTRY, ChangeType.UPDATE,
                        UndoTargets.PANTRY_ITEMS, result.pantryItemId(), previousState(result),
                        "Used " + name(event, result) + " from Pantry", LinkedChangeWriter.PANTRY_PATH));
            }
        }
        return Outcome.applied("meal_plan " + event.mealPlanId() + ": " + deducted + " of "
                + event.deductions().size() + " deducted");
    }

    /** What undo needs to put the stock back: the amount taken, in the item's unit. */
    private static Map<String, Object> previousState(Deduction result) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put(UndoTargets.INGREDIENT_ID, result.ingredientId().toString());
        state.put(UndoTargets.DEDUCTED, result.deducted().toPlainString());
        state.put(UndoTargets.UNIT, result.unit().name());
        state.put("newTotal", result.newTotal().toPlainString());
        return state;
    }

    private String name(MealCookedConfirmed event, Deduction result) {
        return pantry.ingredient(event.householdId(), result.ingredientId())
                .map(PantryQueryService.IngredientRef::name)
                .orElse("an item");
    }
}
