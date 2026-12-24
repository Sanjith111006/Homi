package com.homi.intelligence.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.homi.common.web.UserRef;
import com.homi.intelligence.application.BriefingService;
import com.homi.intelligence.application.BriefingService.Briefing;
import com.homi.intelligence.domain.RuleId;
import com.homi.intelligence.domain.WhatsNextPlanner;
import com.homi.intelligence.domain.WhatsNextPlanner.Kind;
import com.homi.intelligence.domain.WhatsNextPlanner.QuickAction;
import com.homi.intelligence.domain.WhatsNextPlanner.Severity;
import com.homi.recipes.application.RecipeViews.RecipeCard;
import com.homi.wardrobe.application.WardrobeViews.OutfitSuggestionView;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Response bodies of API.md §8.11 (schemas in §7.7), named as in API.md for the contract. Local
 * times are {@code HH:mm} (API.md §2.2).
 */
final class IntelligenceResponses {

    private IntelligenceResponses() {
    }

    /** API.md §7.7 {@code WhatsNextItem}. {@code targetId} is null for a grocery run. */
    @Schema(name = "WhatsNextItem")
    record WhatsNextItemResponse(int rank, Kind kind, String title, String reason, Severity reasonSeverity,
                                 @Nullable UUID targetId, String targetPath, QuickAction quickAction) {

        static WhatsNextItemResponse from(WhatsNextPlanner.Item item) {
            return new WhatsNextItemResponse(item.rank(), item.kind(), item.title(), item.reason(),
                    item.reasonSeverity(), item.targetId(), item.targetPath(), item.quickAction());
        }
    }

    /** API.md §7.7 {@code Briefing}. {@code mealSuggestion} is a {@code RecipeCard}, {@code outfitSuggestion} an {@code OutfitSuggestion}. */
    @Schema(name = "Briefing")
    record BriefingResponse(LocalDate date, Instant generatedAt, SectionResponse tasksToday,
                            SectionResponse choresToday, List<BriefingService.ExpiringItem> expiringSoon,
                            int lowStockCount, @Nullable RecipeCard mealSuggestion,
                            @Nullable OutfitSuggestionView outfitSuggestion,
                            List<MissedChoreResponse> missedYesterday) {

        static BriefingResponse from(Briefing briefing) {
            return new BriefingResponse(briefing.date(), briefing.generatedAt(),
                    SectionResponse.from(briefing.tasksToday()), SectionResponse.from(briefing.choresToday()),
                    briefing.expiringSoon(), briefing.lowStockCount(), briefing.mealSuggestion(),
                    briefing.outfitSuggestion(),
                    briefing.missedYesterday().stream().map(MissedChoreResponse::from).toList());
        }
    }

    /** {@code tasksToday} and {@code choresToday}: the full count and at most 5 items. */
    @Schema(name = "BriefingSection")
    record SectionResponse(int count, List<SectionItemResponse> items) {

        static SectionResponse from(BriefingService.Section section) {
            return new SectionResponse(section.count(), section.items().stream()
                    .map(item -> new SectionItemResponse(item.id(), item.title(), item.dueTime()))
                    .toList());
        }
    }

    @Schema(name = "BriefingItem")
    record SectionItemResponse(UUID id, String title, @Nullable @JsonFormat(pattern = "HH:mm") LocalTime dueTime) {
    }

    /** A chore missed yesterday: the fields of API.md §7.4 {@code ChoreOccurrence}. */
    @Schema(name = "MissedChore")
    record MissedChoreResponse(
            UUID id, UUID choreId, String title,
            @Schema(allowableValues = {"CLEANING", "KITCHEN", "LAUNDRY", "PLANTS", "PETS", "MAINTENANCE", "OTHER"})
            String category,
            LocalDate dueDate,
            @Nullable @JsonFormat(pattern = "HH:mm") LocalTime dueTime,
            LocalDate scheduledDate,
            @Nullable UserRef assignee,
            @Schema(allowableValues = {"PENDING", "DONE", "MISSED"}) String status,
            @JsonProperty("isOverdue") boolean isOverdue,
            @Nullable UserRef completedBy,
            @Nullable Instant completedAt,
            boolean canComplete) {

        static MissedChoreResponse from(BriefingService.MissedChore chore) {
            return new MissedChoreResponse(chore.id(), chore.choreId(), chore.title(), chore.category(),
                    chore.dueDate(), chore.dueTime(), chore.scheduledDate(), chore.assignee(), chore.status(),
                    chore.isOverdue(), chore.completedBy(), chore.completedAt(), chore.canComplete());
        }
    }

    /** {@code POST /action-batches/{id}/undo}. */
    @Schema(name = "UndoResult")
    record UndoResponse(List<String> undoneChanges) {
    }

    /** API.md §7.7 {@code RuleSetting}. */
    @Schema(name = "RuleSetting")
    record RuleSettingResponse(@Schema(implementation = RuleId.class) String ruleId, String name, String description,
                               boolean enabled) {
    }
}
