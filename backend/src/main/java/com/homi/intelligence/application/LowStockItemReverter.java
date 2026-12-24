package com.homi.intelligence.application;

import com.homi.common.error.ConflictException;
import com.homi.common.error.ErrorCode;
import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.common.web.ActionBatchRecorder.ChangeType;
import com.homi.intelligence.domain.ActionBatchChange;
import com.homi.shopping.application.ShoppingService;
import com.homi.shopping.application.ShoppingService.ShoppingItemView;
import com.homi.shopping.application.ShoppingService.SourceView;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Undoes R1: removes the Shopping list item added because stock ran low.
 *
 * <ul>
 *   <li>An item somebody already deleted is gone, so there is nothing to undo.</li>
 *   <li>An item that has since been wanted for another reason as well (added by hand, or for a
 *       recipe) stays on the list, because removing it would lose that request.</li>
 *   <li>An item already ticked as bought gives {@code 409 UNDO_CONFLICT}.</li>
 * </ul>
 */
@Component
class LowStockItemReverter implements ChangeReverter {

    private final ShoppingService shopping;

    LowStockItemReverter(ShoppingService shopping) {
        this.shopping = shopping;
    }

    @Override
    public boolean supports(ActionBatchChange change) {
        return change.getModule() == ChangeModule.SHOPPING && change.getChangeType() == ChangeType.CREATE
                && UndoTargets.SHOPPING_ITEMS.equals(change.getTargetTable());
    }

    @Override
    public void revert(UUID householdId, UUID userId, ActionBatchChange change) {
        shopping.list(householdId).stream()
                .filter(item -> item.id().equals(change.getTargetId()))
                .findFirst()
                .ifPresent(item -> remove(householdId, item));
    }

    private void remove(UUID householdId, ShoppingItemView item) {
        if (item.bought()) {
            throw new ConflictException(ErrorCode.UNDO_CONFLICT);
        }
        if (isOnlyLowStock(item.sources())) {
            shopping.delete(householdId, item.id());
        }
    }

    /** Automatic without a meal plan is exactly a low-stock source; recipe sources name their meal plan. */
    private static boolean isOnlyLowStock(List<SourceView> sources) {
        return sources.stream().allMatch(source -> source.isAutomatic() && source.mealPlanId() == null);
    }
}
