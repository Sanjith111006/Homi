package com.homi.pantry.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.pantry.application.PantryQueryService.IngredientRef;
import com.homi.pantry.application.PantryViews.AddResult;
import com.homi.pantry.application.PantryViews.AdjustResult;
import com.homi.pantry.application.PantryViews.BatchView;
import com.homi.pantry.application.PantryViews.ListQuery;
import com.homi.pantry.application.PantryViews.LogEntryView;
import com.homi.pantry.application.PantryViews.PantryItemView;
import com.homi.pantry.domain.BatchStatus;
import com.homi.pantry.domain.PantryBatch;
import com.homi.pantry.domain.PantryChangeReason;
import com.homi.pantry.domain.PantryItem;
import com.homi.pantry.domain.PantryItemStatus;
import com.homi.pantry.domain.PantryStatusRules;
import com.homi.pantry.domain.StorageLocation;
import com.homi.pantry.persistence.PantryBatchRepository;
import com.homi.pantry.persistence.PantryItemRepository;
import com.homi.pantry.persistence.PantryLogRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Use cases behind the pantry endpoints (API.md §8.6). Callers pass the household and user from
 * the authenticated request and {@code today} in the household's timezone (ARCHITECTURE.md §4.6).
 */
@Service
@Transactional
public class PantryService {

    private final PantryStock stock;
    private final PantryItemRepository items;
    private final PantryBatchRepository batches;
    private final PantryLogRepository log;
    private final PantryQueryService queries;
    private final Clock clock;

    PantryService(PantryStock stock, PantryItemRepository items, PantryBatchRepository batches,
            PantryLogRepository log, PantryQueryService queries, Clock clock) {
        this.stock = stock;
        this.items = items;
        this.batches = batches;
        this.log = log;
        this.queries = queries;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PantryItemView> list(UUID householdId, ListQuery query, LocalDate today) {
        List<PantryItem> all = items.findByHouseholdId(householdId);
        List<PantryItemView> views = toViews(householdId, all, today);
        String q = query.q() == null ? null : query.q().strip().toLowerCase(Locale.ROOT);
        Comparator<PantryItemView> byName = Comparator.comparing(view -> view.ingredient().name().toLowerCase(Locale.ROOT));
        Comparator<PantryItemView> order = query.sort() == PantryViews.Sort.EXPIRY
                ? Comparator.comparing(PantryService::earliestExpiry, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(byName)
                : byName;
        return views.stream()
                .filter(view -> query.includeHidden() || !view.hidden())
                .filter(view -> query.statuses().isEmpty()
                        || view.statuses().stream().anyMatch(query.statuses()::contains))
                .filter(view -> query.locations().isEmpty() || query.locations().contains(view.storageLocation()))
                .filter(view -> query.categories().isEmpty()
                        || query.categories().contains(view.ingredient().category()))
                .filter(view -> q == null || q.isEmpty()
                        || view.ingredient().name().toLowerCase(Locale.ROOT).contains(q))
                .sorted(order)
                .toList();
    }

    @Transactional(readOnly = true)
    public PantryItemView get(UUID householdId, UUID itemId, LocalDate today) {
        return view(householdId, findItem(householdId, itemId), today);
    }

    /** {@code POST /pantry-items} (US-30). */
    public AddResult addStock(UUID householdId, UUID userId, PantryCommandService.AddStock command,
            LocalDate today) {
        PantryCommandService.StockChange change = stock.addStock(householdId, userId, command, today);
        return new AddResult(get(householdId, change.pantryItemId(), today), change.itemCreated());
    }

    /** Current items for these ingredients, hidden ones included (the Done shopping response). */
    @Transactional(readOnly = true)
    public List<PantryItemView> itemsForIngredients(UUID householdId, java.util.Collection<UUID> ingredientIds,
            LocalDate today) {
        if (ingredientIds.isEmpty()) {
            return List.of();
        }
        return list(householdId, new ListQuery(null, null, null, null, true, PantryViews.Sort.NAME), today).stream()
                .filter(item -> ingredientIds.contains(item.ingredient().id()))
                .toList();
    }

    /** {@code PATCH /pantry-items/{id}} (US-31). Quantities change only through {@link #adjust}. */
    public PantryItemView updateSettings(UUID householdId, UUID userId, UUID itemId, BigDecimal lowStockThreshold,
            StorageLocation storageLocation, LocalDate today) {
        if (lowStockThreshold == null || lowStockThreshold.signum() < 0) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "Low-stock threshold must be zero or more");
        }
        PantryItem item = findItem(householdId, itemId);
        item.changeSettings(lowStockThreshold, storageLocation, userId);
        return view(householdId, item, today);
    }

    /**
     * {@code POST /pantry-items/{id}/adjust} (US-34). A positive delta goes to {@code batchId}, or
     * to the batch without an expiry date; a negative one is taken earliest expiry first and clamps
     * at zero (FR-PAN-07). {@code setToZero} is "Used it all".
     */
    public AdjustResult adjust(UUID householdId, UUID userId, UUID itemId, BigDecimal delta, boolean setToZero,
            UUID batchId, UUID actionBatchId, LocalDate today) {
        if (setToZero == (delta != null)) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "Send either a delta or setToZero");
        }
        if (delta != null && delta.signum() == 0) {
            throw new HomiException(ErrorCode.VALIDATION_FAILED, "Delta must not be zero");
        }
        PantryItem item = lockItem(householdId, itemId);
        boolean clamped = false;
        if (setToZero) {
            BigDecimal total = stock.total(item);
            if (total.signum() > 0) {
                stock.deductFromItem(item, total, PantryChangeReason.MANUAL, userId, actionBatchId, today);
            }
        } else if (delta.signum() > 0) {
            stock.addToBatch(item, delta, null, batchId, PantryChangeReason.MANUAL, userId, actionBatchId, today);
        } else {
            clamped = stock.deductFromItem(item, delta.negate(), PantryChangeReason.MANUAL, userId, actionBatchId,
                    today).isClamped();
        }
        return new AdjustResult(view(householdId, item, today), clamped);
    }

    /** {@code POST /pantry-batches/{id}/discard} (FR-PAN-09). Only an expired batch can be discarded. */
    public PantryItemView discardBatch(UUID householdId, UUID userId, UUID batchId, UUID actionBatchId,
            LocalDate today) {
        PantryBatch batch = expiredBatch(householdId, batchId, today);
        PantryItem item = lockItem(householdId, batch.getPantryItemId());
        stock.removeBatch(item, batch, PantryChangeReason.DISCARDED, userId, actionBatchId, today);
        return view(householdId, item, today);
    }

    /** {@code POST /pantry-batches/{id}/keep}: stops expiry prompts for that batch (FR-PAN-09). */
    public PantryItemView keepBatch(UUID householdId, UUID batchId, LocalDate today) {
        PantryBatch batch = expiredBatch(householdId, batchId, today);
        batch.acknowledgeExpiry(clock.instant());
        return view(householdId, findItem(householdId, batch.getPantryItemId()), today);
    }

    /** {@code DELETE /pantry-items/{id}}. Batches and log entries go with it. */
    public void delete(UUID householdId, UUID itemId) {
        PantryItem item = lockItem(householdId, itemId);
        batches.deleteAll(batches.findForItem(householdId, itemId));
        items.delete(item);
    }

    /** {@code GET /pantry-items/{id}/log} (FR-PAN-08), newest first. */
    @Transactional(readOnly = true)
    public Page<LogEntryView> log(UUID householdId, UUID itemId, Pageable pageable) {
        PantryItem item = findItem(householdId, itemId);
        return log.findByHouseholdIdAndPantryItemIdOrderByCreatedAtDesc(householdId, itemId, pageable)
                .map(entry -> new LogEntryView(entry.getId(), entry.getChangeAmount(), item.getUnit(),
                        entry.getReason(), entry.getUserId(), entry.getActionBatchId(), entry.getCreatedAt()));
    }

    private PantryBatch expiredBatch(UUID householdId, UUID batchId, LocalDate today) {
        PantryBatch batch = batches.findByIdAndHouseholdId(batchId, householdId)
                .orElseThrow(() -> HomiException.notFound("Batch"));
        BatchStatus status = PantryStatusRules.batchStatus(batch.toSnapshot(), today);
        if (status != BatchStatus.EXPIRED && status != BatchStatus.EXPIRED_KEPT) {
            throw new HomiException(ErrorCode.INVALID_STATE, "Only an expired batch can be discarded or kept");
        }
        return batch;
    }

    private PantryItem findItem(UUID householdId, UUID itemId) {
        return items.findByIdAndHouseholdId(itemId, householdId)
                .orElseThrow(() -> HomiException.notFound("Pantry item"));
    }

    private PantryItem lockItem(UUID householdId, UUID itemId) {
        return items.lockById(itemId, householdId).orElseThrow(() -> HomiException.notFound("Pantry item"));
    }

    private PantryItemView view(UUID householdId, PantryItem item, LocalDate today) {
        return toViews(householdId, List.of(item), today).getFirst();
    }

    private List<PantryItemView> toViews(UUID householdId, List<PantryItem> forItems, LocalDate today) {
        if (forItems.isEmpty()) {
            return List.of();
        }
        Map<UUID, IngredientRef> refs = queries.ingredients(householdId,
                forItems.stream().map(PantryItem::getIngredientId).toList());
        Map<UUID, List<PantryBatch>> batchesByItem = batches.findForItems(householdId,
                        forItems.stream().map(PantryItem::getId).toList()).stream()
                .collect(Collectors.groupingBy(PantryBatch::getPantryItemId));
        return forItems.stream().map(item -> {
            List<PantryBatch> itemBatches = batchesByItem.getOrDefault(item.getId(), List.of());
            var snapshots = itemBatches.stream().map(PantryBatch::toSnapshot).toList();
            Set<PantryItemStatus> statuses = PantryStatusRules.itemStatuses(snapshots, item.getLowStockThreshold(),
                    today);
            List<BatchView> batchViews = itemBatches.stream()
                    .map(batch -> new BatchView(batch.getId(), batch.getQuantity(), batch.getExpiryDate(),
                            PantryStatusRules.batchStatus(batch.toSnapshot(), today)))
                    .toList();
            return new PantryItemView(item.getId(), refs.get(item.getIngredientId()), item.getUnit(),
                    PantryStatusRules.totalQuantity(snapshots), item.getLowStockThreshold(),
                    item.getStorageLocation(), statuses, batchViews, item.getOutOfStockSince(),
                    PantryStatusRules.isHidden(item.getOutOfStockSince(), today), item.getUpdatedByUserId(),
                    item.getUpdatedAt());
        }).toList();
    }

    private static LocalDate earliestExpiry(PantryItemView view) {
        return view.batches().stream()
                .filter(batch -> batch.quantity().signum() > 0 && batch.expiryDate() != null)
                .map(BatchView::expiryDate)
                .min(Comparator.naturalOrder())
                .orElse(null);
    }
}
