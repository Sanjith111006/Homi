package com.homi.pantry.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.pantry.domain.BatchDeductionPlanner;
import com.homi.pantry.domain.BatchDeductionPlanner.BatchDeduction;
import com.homi.pantry.domain.BatchDeductionPlanner.DeductionPlan;
import com.homi.pantry.domain.Ingredient;
import com.homi.pantry.domain.PantryBatch;
import com.homi.pantry.domain.PantryItem;
import com.homi.pantry.domain.PantryLogEntry;
import com.homi.pantry.domain.PantryStatusRules;
import com.homi.pantry.persistence.IngredientRepository;
import com.homi.pantry.persistence.PantryBatchRepository;
import com.homi.pantry.persistence.PantryItemRepository;
import com.homi.pantry.persistence.PantryLogRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Every pantry quantity change goes through here, so each one locks its item, is logged
 * (FR-PAN-08), keeps the out-of-stock date current (FR-PAN-06) and publishes its events.
 * Callers provide the transaction.
 */
@Component
class PantryStock {

    /** API.md §8.6: expiry dates from today − 30 days to today + 5 years. */
    static final int MAX_DAYS_IN_PAST = 30;
    static final int MAX_YEARS_AHEAD = 5;

    private final IngredientRepository ingredients;
    private final PantryItemRepository items;
    private final PantryBatchRepository batches;
    private final PantryLogRepository log;
    private final ApplicationEventPublisher events;

    PantryStock(IngredientRepository ingredients, PantryItemRepository items, PantryBatchRepository batches,
            PantryLogRepository log, ApplicationEventPublisher events) {
        this.ingredients = ingredients;
        this.items = items;
        this.batches = batches;
        this.log = log;
        this.events = events;
    }

    PantryCommandService.StockChange addStock(UUID householdId, UUID userId, PantryCommandService.AddStock command,
            LocalDate today) {
        requirePositive(command.quantity());
        requireExpiryInRange(command.expiryDate(), today);
        Ingredient ingredient = ingredients.findVisible(command.ingredientId(), householdId)
                .orElseThrow(() -> HomiException.notFound("Ingredient"));

        Optional<PantryItem> existing = items.lockByIngredient(householdId, ingredient.getId());
        PantryItem item = existing.orElseGet(() -> items.save(new PantryItem(householdId, ingredient.getId(),
                command.unit(), defaultThreshold(command, ingredient), command.storageLocation(), userId)));
        if (existing.isPresent() && (command.lowStockThreshold() != null || command.storageLocation() != null)) {
            item.changeSettings(
                    command.lowStockThreshold() != null ? command.lowStockThreshold() : item.getLowStockThreshold(),
                    command.storageLocation() != null ? command.storageLocation() : item.getStorageLocation(),
                    userId);
        }
        BigDecimal amount = command.unit().convert(command.quantity(), item.getUnit())
                .orElseThrow(() -> new HomiException(ErrorCode.UNIT_INCOMPATIBLE,
                        command.unit() + " cannot be converted to " + item.getUnit()));

        BigDecimal newTotal = addToBatch(item, amount, command.expiryDate(), null, command.reason(), userId,
                command.actionBatchId(), today);
        return new PantryCommandService.StockChange(item.getId(), item.getIngredientId(), newTotal, item.getUnit(),
                existing.isEmpty());
    }

    /**
     * Adds {@code amount} (in the item's unit) to {@code targetBatchId}, or to the batch with
     * {@code expiryDate}, creating it if needed. Returns the new total.
     */
    BigDecimal addToBatch(PantryItem item, BigDecimal amount, LocalDate expiryDate, UUID targetBatchId,
            PantryChangeReason reason, UUID userId, UUID actionBatchId, LocalDate today) {
        requirePositive(amount);
        BigDecimal previousTotal = total(item);
        if (targetBatchId != null) {
            PantryBatch target = batches.findById(targetBatchId)
                    .filter(batch -> batch.getHouseholdId().equals(item.getHouseholdId())
                            && batch.getPantryItemId().equals(item.getId()))
                    .orElseThrow(() -> HomiException.notFound("Batch"));
            target.add(amount);
        } else {
            batches.findForMerge(item.getHouseholdId(), item.getId(), expiryDate)
                    .ifPresentOrElse(batch -> batch.add(amount),
                            () -> batches.save(new PantryBatch(item, amount, expiryDate)));
        }
        return recordChange(item, previousTotal, amount, reason, userId, actionBatchId, today);
    }

    /** Deducts {@code amount} (in the item's unit), earliest expiry first, clamping at zero (FR-PAN-07). */
    DeductionPlan deductFromItem(PantryItem item, BigDecimal amount, PantryChangeReason reason, UUID userId,
            UUID actionBatchId, LocalDate today) {
        requirePositive(amount);
        List<PantryBatch> itemBatches = batches.findForItem(item.getHouseholdId(), item.getId());
        BigDecimal previousTotal = total(itemBatches);
        DeductionPlan plan = BatchDeductionPlanner.plan(itemBatches.stream().map(PantryBatch::toSnapshot).toList(),
                amount);
        Map<UUID, PantryBatch> byId = itemBatches.stream()
                .collect(Collectors.toMap(PantryBatch::getId, Function.identity()));
        for (BatchDeduction deduction : plan.deductions()) {
            PantryBatch batch = byId.get(deduction.batchId());
            if (deduction.isDepleted()) {
                batches.delete(batch);
            } else {
                batch.setQuantity(deduction.remaining());
            }
        }
        BigDecimal deducted = amount.subtract(plan.shortfall());
        if (deducted.signum() > 0) {
            recordChange(item, previousTotal, deducted.negate(), reason, userId, actionBatchId, today);
        }
        return plan;
    }

    /** Removes a whole batch, for example a discarded expired one (FR-PAN-09). Returns the new total. */
    BigDecimal removeBatch(PantryItem item, PantryBatch batch, PantryChangeReason reason, UUID userId,
            UUID actionBatchId, LocalDate today) {
        BigDecimal previousTotal = total(item);
        BigDecimal quantity = batch.getQuantity();
        batches.delete(batch);
        if (quantity.signum() == 0) {
            return previousTotal;
        }
        return recordChange(item, previousTotal, quantity.negate(), reason, userId, actionBatchId, today);
    }

    BigDecimal total(PantryItem item) {
        return total(batches.findForItem(item.getHouseholdId(), item.getId()));
    }

    private static BigDecimal total(List<PantryBatch> itemBatches) {
        return PantryStatusRules.totalQuantity(itemBatches.stream().map(PantryBatch::toSnapshot).toList());
    }

    private BigDecimal recordChange(PantryItem item, BigDecimal previousTotal, BigDecimal change,
            PantryChangeReason reason, UUID userId, UUID actionBatchId, LocalDate today) {
        BigDecimal newTotal = previousTotal.add(change);
        log.save(new PantryLogEntry(item, change, reason, userId, actionBatchId));
        item.recordTotal(newTotal, today, userId);
        events.publishEvent(new PantryItemChanged(item.getHouseholdId(), item.getId(), item.getIngredientId(),
                newTotal, item.getUnit(), actionBatchId));
        boolean crossedThreshold = previousTotal.compareTo(item.getLowStockThreshold()) > 0
                && newTotal.compareTo(item.getLowStockThreshold()) <= 0;
        // Used up while already low: it may have been taken off the list since, and now it is really needed.
        boolean ranOut = previousTotal.signum() > 0 && newTotal.signum() == 0;
        if (crossedThreshold || ranOut) {
            events.publishEvent(new PantryItemLowStock(item.getHouseholdId(), item.getId(), item.getIngredientId(),
                    newTotal, item.getLowStockThreshold(), item.getUnit(), actionBatchId));
        }
        return newTotal;
    }

    private static BigDecimal defaultThreshold(PantryCommandService.AddStock command, Ingredient ingredient) {
        if (command.lowStockThreshold() != null) {
            return command.lowStockThreshold();
        }
        return ingredient.getCanonicalUnit().convert(ingredient.getDefaultThreshold(), command.unit())
                .orElse(BigDecimal.ZERO);
    }

    static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "Quantity must be positive");
        }
    }

    private static void requireExpiryInRange(LocalDate expiryDate, LocalDate today) {
        if (expiryDate != null && (expiryDate.isBefore(today.minusDays(MAX_DAYS_IN_PAST))
                || expiryDate.isAfter(today.plusYears(MAX_YEARS_AHEAD)))) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED,
                    "Expiry date must be between 30 days ago and 5 years from today");
        }
    }
}
