package com.homi.intelligence.application;

import com.homi.common.error.ConflictException;
import com.homi.common.error.ErrorCode;
import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.common.web.ActionBatchRecorder.ChangeType;
import com.homi.household.application.HouseholdTime;
import com.homi.intelligence.domain.ActionBatchChange;
import com.homi.pantry.application.PantryCommandService;
import com.homi.pantry.application.PantryCommandService.AddStock;
import com.homi.pantry.application.PantryCommandService.Deduction;
import com.homi.pantry.application.Unit;
import com.homi.pantry.application.PantryChangeReason;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Undoes R5 and R9 through the pantry's public commands, logged with reason {@code UNDO}:
 *
 * <ul>
 *   <li>R5 (cooked): the deducted amount is added back. The pantry interface has no "restore the
 *       previous batches" operation yet (API.md §9.1), so it returns as one batch without an
 *       expiry date.</li>
 *   <li>R9 (restocked): the added amount is deducted again, earliest expiry first. For a new item
 *       that is exactly the batch R9 added; the emptied item stays in the pantry at zero.</li>
 * </ul>
 *
 * Stock that can no longer be taken back (the item was deleted, or less is left than was added)
 * gives {@code 409 UNDO_CONFLICT}, so the whole undo rolls back.
 */
@Component
class PantryStockReverter implements ChangeReverter {

    private final PantryCommandService pantry;
    private final HouseholdTime householdTime;

    PantryStockReverter(PantryCommandService pantry, HouseholdTime householdTime) {
        this.pantry = pantry;
        this.householdTime = householdTime;
    }

    @Override
    public boolean supports(ActionBatchChange change) {
        Map<String, Object> state = change.getPreviousState();
        return change.getModule() == ChangeModule.PANTRY && change.getChangeType() == ChangeType.UPDATE
                && UndoTargets.PANTRY_ITEMS.equals(change.getTargetTable()) && state != null
                && state.get(UndoTargets.INGREDIENT_ID) != null
                && (isDeduction(state) || isRestock(state));
    }

    @Override
    public void revert(UUID householdId, UUID userId, ActionBatchChange change) {
        Map<String, Object> state = change.getPreviousState();
        UUID ingredientId = UUID.fromString(String.valueOf(state.get(UndoTargets.INGREDIENT_ID)));
        LocalDate today = householdTime.today(householdId);
        if (isDeduction(state)) {
            BigDecimal amount = new BigDecimal(String.valueOf(state.get(UndoTargets.DEDUCTED)));
            if (amount.signum() > 0) {
                pantry.addStock(householdId, userId, new AddStock(ingredientId, amount,
                        Unit.valueOf(String.valueOf(state.get(UndoTargets.UNIT))), null, PantryChangeReason.UNDO,
                        null, null, null), today);
            }
            return;
        }
        BigDecimal amount = new BigDecimal(String.valueOf(state.get(UndoTargets.ADDED)));
        Deduction result = pantry.deduct(householdId, userId, ingredientId, amount,
                Unit.valueOf(String.valueOf(state.get(UndoTargets.ADDED_UNIT))), PantryChangeReason.UNDO, null,
                today);
        if (result.outcome() != Deduction.Outcome.DEDUCTED) {
            throw new ConflictException(ErrorCode.UNDO_CONFLICT);
        }
    }

    private static boolean isDeduction(Map<String, Object> state) {
        return state.get(UndoTargets.DEDUCTED) != null && state.get(UndoTargets.UNIT) != null;
    }

    private static boolean isRestock(Map<String, Object> state) {
        return state.get(UndoTargets.ADDED) != null && state.get(UndoTargets.ADDED_UNIT) != null;
    }
}
