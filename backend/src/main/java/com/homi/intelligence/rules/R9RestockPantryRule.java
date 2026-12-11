package com.homi.intelligence.rules;

import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.common.web.ActionBatchRecorder.ChangeType;
import com.homi.common.web.ActionBatchRecorder.RecordedChange;
import com.homi.household.application.HouseholdTime;
import com.homi.intelligence.application.RuleRunner;
import com.homi.intelligence.application.RuleRunner.Outcome;
import com.homi.intelligence.domain.RuleId;
import com.homi.pantry.application.PantryCommandService;
import com.homi.pantry.application.PantryCommandService.AddStock;
import com.homi.pantry.application.PantryCommandService.StockChange;
import com.homi.pantry.application.PantryQueryService;
import com.homi.pantry.domain.PantryChangeReason;
import com.homi.shopping.application.ShoppingCompleted;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * R9 (PRD §9.8.2, J3): items confirmed on the Done shopping screen go into the pantry, merging
 * into the batch with the same expiry date (FR-PAN-04), in the same transaction. Lines without a
 * quantity have nothing to add. Runs once per Done shopping, which is idempotent (IK).
 */
@Component
class R9RestockPantryRule {

    private final RuleRunner runner;
    private final PantryCommandService pantryCommands;
    private final PantryQueryService pantry;
    private final HouseholdTime householdTime;
    private final LinkedChangeWriter changes;

    R9RestockPantryRule(RuleRunner runner, PantryCommandService pantryCommands, PantryQueryService pantry,
                        HouseholdTime householdTime, LinkedChangeWriter changes) {
        this.runner = runner;
        this.pantryCommands = pantryCommands;
        this.pantry = pantry;
        this.householdTime = householdTime;
        this.changes = changes;
    }

    @EventListener
    void on(ShoppingCompleted event) {
        runner.runInTransaction(RuleId.R9, event, event.householdId(), event.actionBatchId(), () -> apply(event));
    }

    private Outcome apply(ShoppingCompleted event) {
        LocalDate today = householdTime.today(event.householdId());
        int added = 0;
        for (ShoppingCompleted.Item item : event.items()) {
            if (item.quantity() == null || item.unit() == null || item.quantity().signum() <= 0) {
                continue;
            }
            StockChange change = pantryCommands.addStock(event.householdId(), event.userId(), new AddStock(
                    item.ingredientId(), item.quantity(), item.unit(), item.expiryDate(), PantryChangeReason.SHOPPING,
                    event.actionBatchId(), null, null), today);
            added++;
            changes.record(event.actionBatchId(), recordedChange(event, item, change));
        }
        return Outcome.applied(added + " of " + event.items().size() + " items added to the pantry");
    }

    private RecordedChange recordedChange(ShoppingCompleted event, ShoppingCompleted.Item item, StockChange change) {
        String name = pantry.ingredient(event.householdId(), item.ingredientId())
                .map(PantryQueryService.IngredientRef::name)
                .orElse("An item");
        if (change.itemCreated()) {
            return RecordedChange.created(ChangeModule.PANTRY, "pantry_items", change.pantryItemId(),
                    "Added " + name + " to Pantry", LinkedChangeWriter.PANTRY_PATH);
        }
        Map<String, Object> previous = new LinkedHashMap<>();
        previous.put("ingredientId", item.ingredientId().toString());
        previous.put("added", item.quantity().toPlainString());
        previous.put("addedUnit", item.unit().name());
        previous.put("expiryDate", item.expiryDate() == null ? null : item.expiryDate().toString());
        previous.put("newTotal", change.newTotal().toPlainString());
        return new RecordedChange(ChangeModule.PANTRY, ChangeType.UPDATE, "pantry_items", change.pantryItemId(),
                previous, "Restocked " + name + " in Pantry", LinkedChangeWriter.PANTRY_PATH);
    }
}
