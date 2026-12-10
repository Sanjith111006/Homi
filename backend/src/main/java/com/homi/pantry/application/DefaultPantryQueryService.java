package com.homi.pantry.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.homi.pantry.domain.BatchStatus;
import com.homi.pantry.domain.PantryBatch;
import com.homi.pantry.domain.PantryItem;
import com.homi.pantry.domain.PantryStatusRules;
import com.homi.pantry.domain.Unit;
import com.homi.pantry.persistence.PantryBatchRepository;
import com.homi.pantry.persistence.PantryItemRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class DefaultPantryQueryService implements PantryQueryService {

    private final PantryItemRepository items;
    private final PantryBatchRepository batches;

    DefaultPantryQueryService(PantryItemRepository items, PantryBatchRepository batches) {
        this.items = items;
        this.batches = batches;
    }

    @Override
    public Map<UUID, IngredientStock> stockFor(UUID householdId, Map<UUID, Unit> requestedUnits, LocalDate today) {
        Map<UUID, IngredientStock> result = new HashMap<>();
        if (requestedUnits.isEmpty()) {
            return result;
        }
        List<PantryItem> found = items.findByHouseholdIdAndIngredientIdIn(householdId, requestedUnits.keySet());
        Map<UUID, List<PantryBatch>> batchesByItem = batchesByItem(householdId, found);

        for (PantryItem item : found) {
            List<PantryBatch> itemBatches = batchesByItem.getOrDefault(item.getId(), List.of());
            BigDecimal total = PantryStatusRules.totalQuantity(itemBatches.stream().map(PantryBatch::toSnapshot).toList());
            boolean expiringSoon = itemBatches.stream()
                    .filter(batch -> batch.getQuantity().signum() > 0)
                    .anyMatch(batch -> PantryStatusRules.batchStatus(batch.toSnapshot(), today) == BatchStatus.EXPIRING_SOON);
            Unit requested = requestedUnits.get(item.getIngredientId());
            IngredientStock stock = item.getUnit().convert(total, requested)
                    .map(amount -> new IngredientStock(item.getIngredientId(), StockState.AVAILABLE, amount, expiringSoon))
                    .orElseGet(() -> new IngredientStock(item.getIngredientId(), StockState.UNIT_MISMATCH, null, expiringSoon));
            result.put(item.getIngredientId(), stock);
        }
        for (UUID ingredientId : requestedUnits.keySet()) {
            result.putIfAbsent(ingredientId, new IngredientStock(ingredientId, StockState.NOT_IN_PANTRY, null, false));
        }
        return result;
    }

    @Override
    public List<ExpiringBatch> expiringWithin(UUID householdId, int days, LocalDate today) {
        if (days < 0) {
            throw new IllegalArgumentException("Days must not be negative");
        }
        List<PantryBatch> expiring = batches.findExpiring(householdId, today, today.plusDays(days));
        Map<UUID, PantryItem> itemsById = items.findAllById(
                        expiring.stream().map(PantryBatch::getPantryItemId).distinct().toList()).stream()
                .filter(item -> item.getHouseholdId().equals(householdId))
                .collect(Collectors.toMap(PantryItem::getId, Function.identity()));
        return expiring.stream()
                .filter(batch -> itemsById.containsKey(batch.getPantryItemId()))
                .map(batch -> {
                    PantryItem item = itemsById.get(batch.getPantryItemId());
                    return new ExpiringBatch(item.getId(), item.getIngredientId(), batch.getId(), batch.getQuantity(),
                            item.getUnit(), batch.getExpiryDate());
                })
                .toList();
    }

    @Override
    public List<LowStockItem> lowStockItems(UUID householdId) {
        List<PantryItem> all = items.findByHouseholdId(householdId);
        Map<UUID, List<PantryBatch>> batchesByItem = batchesByItem(householdId, all);
        return all.stream()
                .map(item -> new LowStockItem(item.getId(), item.getIngredientId(),
                        PantryStatusRules.totalQuantity(batchesByItem.getOrDefault(item.getId(), List.of()).stream()
                                .map(PantryBatch::toSnapshot).toList()),
                        item.getLowStockThreshold(), item.getUnit()))
                .filter(low -> low.total().compareTo(low.threshold()) <= 0)
                .toList();
    }

    private Map<UUID, List<PantryBatch>> batchesByItem(UUID householdId, List<PantryItem> forItems) {
        if (forItems.isEmpty()) {
            return Map.of();
        }
        return batches.findForItems(householdId, forItems.stream().map(PantryItem::getId).toList()).stream()
                .collect(Collectors.groupingBy(PantryBatch::getPantryItemId));
    }
}
