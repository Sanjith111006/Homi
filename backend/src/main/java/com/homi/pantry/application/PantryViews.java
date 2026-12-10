package com.homi.pantry.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.homi.pantry.application.PantryQueryService.IngredientRef;
import com.homi.pantry.domain.BatchStatus;
import com.homi.pantry.domain.IngredientCategory;
import com.homi.pantry.domain.PantryChangeReason;
import com.homi.pantry.domain.PantryItemStatus;
import com.homi.pantry.domain.StorageLocation;
import com.homi.pantry.domain.Unit;

/** Read models returned by {@link PantryService}; the web layer maps them to API.md §7 schemas. */
public final class PantryViews {

    private PantryViews() {
    }

    /** {@code PantryItem} (API.md §7). {@code hidden}: out of stock for more than 7 days (FR-PAN-06). */
    public record PantryItemView(UUID id, IngredientRef ingredient, Unit unit, BigDecimal total,
            BigDecimal lowStockThreshold, StorageLocation storageLocation, Set<PantryItemStatus> statuses,
            List<BatchView> batches, LocalDate outOfStockSince, boolean hidden, UUID updatedByUserId,
            Instant updatedAt) {
    }

    public record BatchView(UUID id, BigDecimal quantity, LocalDate expiryDate, BatchStatus status) {
    }

    public record LogEntryView(UUID id, BigDecimal changeAmount, Unit unit, PantryChangeReason reason, UUID userId,
            UUID actionBatchId, Instant createdAt) {
    }

    /** Filters of {@code GET /pantry-items}. Empty sets mean "any". */
    public record ListQuery(Set<PantryItemStatus> statuses, Set<StorageLocation> locations,
            Set<IngredientCategory> categories, String q, boolean includeHidden, Sort sort) {

        public ListQuery {
            statuses = statuses == null ? Set.of() : Set.copyOf(statuses);
            locations = locations == null ? Set.of() : Set.copyOf(locations);
            categories = categories == null ? Set.of() : Set.copyOf(categories);
            sort = sort == null ? Sort.NAME : sort;
        }

        public static ListQuery all() {
            return new ListQuery(null, null, null, null, false, Sort.NAME);
        }
    }

    public enum Sort {
        NAME,
        /** Earliest expiry of a batch with stock first; items without one last. */
        EXPIRY
    }

    /** {@code created}: a new item ({@code 201}); otherwise merged ({@code 200}). */
    public record AddResult(PantryItemView item, boolean created) {
    }

    /** {@code clamped}: more was removed than the item held, so it went to zero (PRD §13.3). */
    public record AdjustResult(PantryItemView item, boolean clamped) {
    }
}
