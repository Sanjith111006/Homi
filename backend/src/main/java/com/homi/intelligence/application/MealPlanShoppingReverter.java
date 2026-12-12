package com.homi.intelligence.application;

import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.common.web.ActionBatchRecorder.ChangeType;
import com.homi.intelligence.domain.ActionBatchChange;
import com.homi.shopping.application.ShoppingCommandService;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Undoes R2: removes a meal plan's contributions from the unbought Shopping list lines. */
@Component
class MealPlanShoppingReverter implements ChangeReverter {

    static final String TARGET_TABLE = "shopping_item_sources";

    private final ShoppingCommandService shopping;

    MealPlanShoppingReverter(ShoppingCommandService shopping) {
        this.shopping = shopping;
    }

    @Override
    public boolean supports(ActionBatchChange change) {
        return change.getModule() == ChangeModule.SHOPPING && change.getChangeType() == ChangeType.UPDATE
                && TARGET_TABLE.equals(change.getTargetTable());
    }

    @Override
    public void revert(UUID householdId, UUID userId, ActionBatchChange change) {
        UUID mealPlanId = UUID.fromString(String.valueOf(change.getPreviousState().get("mealPlanId")));
        shopping.removeMealPlanContributions(householdId, mealPlanId);
    }
}
