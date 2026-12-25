package com.homi.pantry.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.homi.common.web.UserRef;
import com.homi.pantry.application.PantryQueryService.IngredientRef;
import com.homi.pantry.application.PantryViews.BatchView;
import com.homi.pantry.application.PantryViews.LogEntryView;
import com.homi.pantry.application.PantryViews.PantryItemView;
import com.homi.pantry.domain.BatchStatus;
import com.homi.pantry.domain.PantryItemStatus;
import com.homi.pantry.domain.StorageLocation;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;

/** Response bodies of API.md §7.5. */
public final class PantryResponses {

    private PantryResponses() {
    }

    /** API.md §7.5 {@code PantryItem}. Public: the Done shopping response returns these too. */
    @Schema(name = "PantryItem")
    public record PantryItemResponse(UUID id, IngredientRef ingredient, Unit unit, BigDecimal totalQuantity,
            BigDecimal lowStockThreshold, @Nullable StorageLocation storageLocation, List<PantryItemStatus> status,
            @Nullable LocalDate nearestExpiryDate, List<BatchResponse> batches, @Nullable UserRef updatedBy, Instant updatedAt) {

        public static PantryItemResponse from(PantryItemView view, KitchenMembers members) {
            return new PantryItemResponse(view.id(), view.ingredient(), view.unit(), view.total(),
                    view.lowStockThreshold(), view.storageLocation(),
                    view.statuses().stream().sorted().toList(),
                    view.batches().stream()
                            .filter(batch -> batch.quantity().signum() > 0)
                            .map(BatchView::expiryDate)
                            .filter(Objects::nonNull)
                            .min(Comparator.naturalOrder())
                            .orElse(null),
                    view.batches().stream().map(BatchResponse::from).toList(),
                    members.ref(view.updatedByUserId()), view.updatedAt());
        }
    }

    @Schema(name = "PantryBatch")
    public record BatchResponse(UUID id, BigDecimal quantity, @Nullable LocalDate expiryDate, BatchStatus status) {

        public static BatchResponse from(BatchView view) {
            return new BatchResponse(view.id(), view.quantity(), view.expiryDate(), view.status());
        }
    }

    @Schema(name = "PantryLogEntry")
    public record LogEntryResponse(UUID id, BigDecimal changeAmount, Unit unit, PantryChangeReason reason,
            @Nullable UserRef user, Instant createdAt) {

        public static LogEntryResponse from(LogEntryView view, KitchenMembers members) {
            return new LogEntryResponse(view.id(), view.changeAmount(), view.unit(), view.reason(),
                    members.ref(view.userId()), view.createdAt());
        }
    }
}
