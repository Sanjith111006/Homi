package com.homi.intelligence.rules;

import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.common.web.ActionBatchRecorder.RecordedChange;
import com.homi.intelligence.application.RuleRunner;
import com.homi.intelligence.application.RuleRunner.Outcome;
import com.homi.intelligence.application.UndoTargets;
import com.homi.intelligence.domain.RuleId;
import com.homi.pantry.application.PantryItemLowStock;
import com.homi.pantry.application.PantryQueryService;
import com.homi.shopping.application.ShoppingCommandService;
import com.homi.shopping.application.ShoppingCommandService.AddOutcome;
import com.homi.shopping.application.ShoppingCommandService.AddRequest;
import com.homi.shopping.application.ShoppingSource;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * R1 (PRD §9.8.2): an item that runs low is added to the Shopping list (source Low stock), in the
 * transaction of the change that made it low. Idempotent by {@code R1:pantry_item:{id}}.
 */
@Component
class R1LowStockToShoppingRule {

    private final RuleRunner runner;
    private final ShoppingCommandService shopping;
    private final PantryQueryService pantry;
    private final LinkedChangeWriter changes;

    R1LowStockToShoppingRule(RuleRunner runner, ShoppingCommandService shopping, PantryQueryService pantry,
                             LinkedChangeWriter changes) {
        this.runner = runner;
        this.shopping = shopping;
        this.pantry = pantry;
        this.changes = changes;
    }

    @EventListener
    void on(PantryItemLowStock event) {
        runner.runInTransaction(RuleId.R1, event, event.householdId(), event.actionBatchId(), () -> apply(event));
    }

    private Outcome apply(PantryItemLowStock event) {
        String sourceKey = "R1:pantry_item:" + event.pantryItemId();
        AddOutcome outcome = shopping.addOrMerge(event.householdId(), null, AddRequest.ingredient(
                event.ingredientId(), null, null, ShoppingSource.LOW_STOCK, null, sourceKey));
        if (outcome.result() == AddOutcome.Result.ALREADY_ADDED) {
            return Outcome.duplicate(sourceKey);
        }
        if (outcome.result() == AddOutcome.Result.CREATED) {
            String name = pantry.ingredient(event.householdId(), event.ingredientId())
                    .map(PantryQueryService.IngredientRef::name)
                    .orElse("An item");
            changes.record(event.actionBatchId(), RecordedChange.created(ChangeModule.SHOPPING,
                    UndoTargets.SHOPPING_ITEMS, outcome.shoppingItemId(), "Added " + name + " to Shopping list",
                    LinkedChangeWriter.SHOPPING_PATH));
        }
        return Outcome.applied(sourceKey + " " + outcome.result());
    }
}
