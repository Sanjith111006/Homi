package com.homi.pantry.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import com.homi.pantry.domain.BatchDeductionPlanner.DeductionPlan;
import com.homi.pantry.domain.PantryChangeReason;
import com.homi.pantry.domain.PantryItem;
import com.homi.pantry.domain.Unit;
import com.homi.pantry.persistence.PantryItemRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class DefaultPantryCommandService implements PantryCommandService {

    private final PantryStock stock;
    private final PantryItemRepository items;

    DefaultPantryCommandService(PantryStock stock, PantryItemRepository items) {
        this.stock = stock;
        this.items = items;
    }

    @Override
    public StockChange addStock(UUID householdId, UUID userId, AddStock command, LocalDate today) {
        return stock.addStock(householdId, userId, command, today);
    }

    @Override
    public Deduction deduct(UUID householdId, UUID userId, UUID ingredientId, BigDecimal quantity, Unit unit,
            PantryChangeReason reason, UUID actionBatchId, LocalDate today) {
        PantryStock.requirePositive(quantity);
        Optional<PantryItem> found = items.lockByIngredient(householdId, ingredientId);
        if (found.isEmpty()) {
            return new Deduction(ingredientId, null, Deduction.Outcome.NOT_IN_PANTRY, null, null, null, null);
        }
        PantryItem item = found.get();
        Optional<BigDecimal> amount = unit.convert(quantity, item.getUnit());
        if (amount.isEmpty()) {
            return new Deduction(ingredientId, item.getId(), Deduction.Outcome.UNIT_INCOMPATIBLE, null, null,
                    stock.total(item), item.getUnit());
        }
        DeductionPlan plan = stock.deductFromItem(item, amount.get(), reason, userId, actionBatchId, today);
        return new Deduction(ingredientId, item.getId(),
                plan.isClamped() ? Deduction.Outcome.CLAMPED : Deduction.Outcome.DEDUCTED,
                amount.get().subtract(plan.shortfall()), plan.shortfall(), stock.total(item), item.getUnit());
    }
}
