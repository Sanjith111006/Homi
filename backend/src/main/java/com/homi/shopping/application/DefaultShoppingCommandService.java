package com.homi.shopping.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.homi.pantry.application.Unit;
import com.homi.shopping.domain.ShoppingItem;
import com.homi.shopping.domain.ShoppingItemSource;
import com.homi.shopping.persistence.ShoppingItemRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class DefaultShoppingCommandService implements ShoppingCommandService {

    private final ShoppingItemRepository shopping;

    DefaultShoppingCommandService(ShoppingItemRepository shopping) {
        this.shopping = shopping;
    }

    @Override
    public AddOutcome addOrMerge(UUID householdId, UUID userId, AddRequest request) {
        if (request.sourceKey() != null && shopping.existsSourceKey(request.sourceKey())) {
            return new AddOutcome(null, AddOutcome.Result.ALREADY_ADDED);
        }
        if (request.quantity() != null && request.quantity().signum() <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        Optional<ShoppingItem> open = request.ingredientId() != null
                ? shopping.findByHouseholdIdAndIngredientIdAndBoughtFalse(householdId, request.ingredientId())
                : shopping.findOpenByCustomName(householdId, request.customName().strip());

        if (open.isEmpty()) {
            String unit = request.unit() == null ? null : request.unit().name();
            ShoppingItem created = request.ingredientId() != null
                    ? ShoppingItem.forIngredient(householdId, request.ingredientId(), request.quantity(), unit, userId)
                    : ShoppingItem.custom(householdId, request.customName(), request.quantity(), unit, userId);
            created.addSource(request.source(), request.mealPlanId(), request.sourceKey(), request.quantity());
            shopping.save(created);
            return new AddOutcome(created.getId(), AddOutcome.Result.CREATED);
        }

        ShoppingItem item = open.get();
        BigDecimal contribution = null;
        if (request.quantity() != null) {
            if (item.getQuantity() == null) {
                item.setQuantity(request.quantity(), request.unit().name());
                contribution = request.quantity();
            } else {
                // Merged in the line's unit; a contribution in an unconvertible unit keeps its source but not its amount.
                contribution = request.unit().convert(request.quantity(), Unit.valueOf(item.getUnit())).orElse(null);
                if (contribution != null) {
                    item.setQuantity(item.getQuantity().add(contribution), item.getUnit());
                }
            }
        }
        item.addSource(request.source(), request.mealPlanId(), request.sourceKey(), contribution);
        return new AddOutcome(item.getId(), AddOutcome.Result.MERGED);
    }

    @Override
    public void removeMealPlanContributions(UUID householdId, UUID mealPlanId) {
        for (ShoppingItem item : shopping.findOpenWithSources(householdId)) {
            List<ShoppingItemSource> removed = item.getSources().stream()
                    .filter(source -> mealPlanId.equals(source.getMealPlanId()))
                    .toList();
            if (removed.isEmpty()) {
                continue;
            }
            item.removeSourcesForMealPlan(mealPlanId);
            if (item.getSources().isEmpty()) {
                shopping.delete(item);
                continue;
            }
            if (item.getQuantity() != null) {
                BigDecimal remaining = removed.stream()
                        .map(ShoppingItemSource::getQuantity)
                        .filter(quantity -> quantity != null)
                        .reduce(item.getQuantity(), BigDecimal::subtract);
                if (remaining.signum() > 0) {
                    item.setQuantity(remaining, item.getUnit());
                } else {
                    item.setQuantity(null, null);
                }
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long countOpen(UUID householdId) {
        return shopping.countByHouseholdIdAndBoughtFalse(householdId);
    }
}
